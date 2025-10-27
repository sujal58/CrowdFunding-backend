package com.project.crowdfunding.Services.AuthService;

import com.project.crowdfunding.Entity.User;
import com.project.crowdfunding.Enums.AuthProvider;
import com.project.crowdfunding.Repository.UserRepository;
import com.project.crowdfunding.utils.RoleAssignHelper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;


@Slf4j
@Service
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RoleAssignHelper roleAssignHelper;

    public CustomOAuth2UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, RoleAssignHelper roleAssignHelper) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.roleAssignHelper = roleAssignHelper;
    }

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {

        OAuth2User oAuth2User = super.loadUser(userRequest);

        String email = oAuth2User.getAttribute("email");
        String provider = userRequest.getClientRegistration().getRegistrationId().toUpperCase();

        if(email == null){
            throw new OAuth2AuthenticationException("Email not found from OAuth provider");
        }
        User user = userRepository.findByEmail(email).orElse(null);

        if(user != null){
            //user exist now checking provider
            if(!user.getProvider().name().equals(provider)) {
                OAuth2Error error = new OAuth2Error("email_conflict","Email already registered using different login method.", null);
                throw new OAuth2AuthenticationException(error, error.getDescription());
            }
        }else {
            User newUser = new User();
            newUser.setEmail(email);
            newUser.setName(oAuth2User.getAttribute("name") != null
                    ? oAuth2User.getAttribute("name")
                    : email.split("@")[0]);
            newUser.setUsername(email.split("@")[0]);
            newUser.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
//          newUser.setProvider(provider);
            newUser.setRoles(roleAssignHelper.assignRoles(Set.of("user")));
            newUser.setProvider(AuthProvider.valueOf(provider.toUpperCase()));
            user = userRepository.save(newUser);
        }

            return new DefaultOAuth2User(
                Collections.singleton(new SimpleGrantedAuthority(user.getRoles().toString())),
                    oAuth2User.getAttributes(),
                    "email"
                );
    }
}
