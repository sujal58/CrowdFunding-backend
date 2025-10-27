package com.project.crowdfunding.Services.AuthService;

import com.project.crowdfunding.Entity.User;
import com.project.crowdfunding.Services.UserService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class OAuth2SuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final JwtService jwtService;
    private final UserService userService;

    public OAuth2SuccessHandler(JwtService jwtService, UserService userService) {
        this.jwtService = jwtService;
        this.userService = userService;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        OAuth2User oAuth2User = (OAuth2User)authentication.getPrincipal();
        String email = oAuth2User.getAttribute("email").toString();
        User authenticatedUser = userService.getUserByEmail(email);

        String jwt = jwtService.GenerateToken(email.split("@")[0]);

//        String redirectUrl = "http://localhost:5173/oauth-success?token="+jwt;
//        List<String> roles = oAuth2User.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();

        String redirectUrl = String.format(
                "http://localhost:5173/oauth-success?token=%s&userId=%s&roles=%s&status=%s",
                jwt,
                authenticatedUser.getUserId().toString(),
                String.join(",", authenticatedUser.getRoles().stream().map(role -> role.getRoleName().toString()).toList()),
                authenticatedUser.getKycStatus().toString()
        );
        getRedirectStrategy().sendRedirect(request, response, redirectUrl);
    }
}
