package com.project.crowdfunding.Services.AuthService;

import com.project.crowdfunding.Entity.User;
import com.project.crowdfunding.Exception.ApiException;
import com.project.crowdfunding.Repository.RoleRepository;
import com.project.crowdfunding.Repository.UserRepository;
import com.project.crowdfunding.dto.request.LoginRequestDto;
import com.project.crowdfunding.dto.request.SignUpRequestDto;
import com.project.crowdfunding.dto.response.LoginResponseDto;
import com.project.crowdfunding.dto.response.SignUpResponseDto;
import com.project.crowdfunding.utils.RoleAssignHelper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    private final RoleRepository roleRepository;

    private final ModelMapper modelMapper;

    private final AuthenticationManager authenticationManager;

    private final UserDetailsServiceImpl userDetailsServiceImpl;

    private final JwtService jwtService;

    private final RoleAssignHelper roleAssignHelper;



    @Transactional
    public SignUpResponseDto registerUser(SignUpRequestDto dto){
        if(userRepository.existsByUsername(dto.getUsername())){
            throw new ApiException("User having same username already exist");
        }

        if(userRepository.existsByEmail(dto.getEmail())){
            throw new ApiException("User having same Email already exist");
        }

        // Hash the password before constructing the User
        String hashedPassword = passwordEncoder.encode(dto.getPassword());
        dto.setPassword(hashedPassword);

        User user = modelMapper.map(dto, User.class);

        user.setRoles(roleAssignHelper.assignRoles(dto.getRoles()));
        User savedUser = userRepository.save(user);
        return new SignUpResponseDto(savedUser.getUserId(),
                savedUser.getEmail(),
                savedUser.getUsername(),
                savedUser.getRoles()
        );
    }

    @Transactional
    public User registerOAuthUser(SignUpRequestDto dto){
        if(userRepository.existsByUsername(dto.getUsername())){
            throw new ApiException("User having same username already exist");
        }

        if(userRepository.existsByEmail(dto.getEmail())){
            throw new ApiException("User having same Email already exist");
        }

        // Hash the password before constructing the User
        String hashedPassword = passwordEncoder.encode(dto.getPassword());
        dto.setPassword(hashedPassword);

        User user = modelMapper.map(dto, User.class);

        user.setRoles(roleAssignHelper.assignRoles(dto.getRoles()));
        return userRepository.save(user);
    }

    public LoginResponseDto login(LoginRequestDto dto){

        Optional<User> optionalUser = userRepository.findByUsername(dto.getEmail_username());

        if(optionalUser.isEmpty()){
            optionalUser = userRepository.findByEmail(dto.getEmail_username());
        }

        if(optionalUser.isEmpty()){
            throw new UsernameNotFoundException("Invalid username or Email!");
        }

        User user = optionalUser.get();

        try{
            Authentication authentication = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(user.getUsername(), dto.getPassword()));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            String JwtToken = jwtService.GenerateToken(userDetails.getUsername());

            List<String> roles = userDetails.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
            return new LoginResponseDto(user.getUserId().toString(), JwtToken, roles, user.getKycStatus().toString());
        }catch (BadCredentialsException e){
            throw new BadCredentialsException("Invalid username and password!");
        }catch (Exception e){
            throw new ApiException("Exception while login: "+ e.getMessage());
        }

    }



}
