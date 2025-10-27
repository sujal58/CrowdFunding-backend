package com.project.crowdfunding.Config;

import com.project.crowdfunding.Exception.CustomAccessDeniedHandler;
import com.project.crowdfunding.Services.AuthService.CustomOAuth2UserService;
import com.project.crowdfunding.Services.AuthService.OAuth2SuccessHandler;
import com.project.crowdfunding.Services.AuthService.UserDetailsServiceImpl;
import com.project.crowdfunding.utils.AuthEntryPointJwt;
import com.project.crowdfunding.utils.JwtAuthFilter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Slf4j
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final UserDetailsServiceImpl userDetailsServiceImpl;
    private final PasswordEncoder passwordEncoder;
    private final JwtAuthFilter jwtAuthFilter;
    private final AuthEntryPointJwt authEntryPointJwt;
    private final CustomAccessDeniedHandler accessDeniedHandler;
    private final CustomOAuth2UserService oAuth2UserService;
    private final OAuth2SuccessHandler oAuth2SuccessHandler;

    @Bean
    public SecurityFilterChain customSecurityFilter(HttpSecurity http) throws Exception{

        return http
                .authorizeHttpRequests(request ->
                        request.requestMatchers(Role_Creator).hasAuthority("ROLE_USER")
                                .requestMatchers("/api/v1/roles","/api/v1/users", "/api/v1/kyc/status/**").hasAuthority("ROLE_ADMIN")
                                .requestMatchers("api/v1/kyc/submit").authenticated()
                                .anyRequest().permitAll()
                        )
                .httpBasic(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .oauth2Login(oauth2 ->
                        oauth2
                                .userInfoEndpoint(userInfo -> userInfo.userService(oAuth2UserService))
                                .successHandler(oAuth2SuccessHandler)
                                .failureHandler((request, response, exception) -> {
                                    log.error("OAuth2 authentication failed: {}", exception.getMessage(), exception);
                                    String message = URLEncoder.encode(exception.getMessage(), StandardCharsets.UTF_8);

                                    String redirectUrl = "http://localhost:5173/oauth-error?error=" + message;
                                    response.sendRedirect(redirectUrl);
                                })

                )
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(ex ->
                        ex
                                .authenticationEntryPoint(authEntryPointJwt)
                                .accessDeniedHandler(accessDeniedHandler)

                )
                .build();
    }


    public AuthenticationProvider authenticationProvider(){
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsServiceImpl);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }


    private String[] Role_Creator =
            {
//                "/api/v1/campaigns",
                "/api/v1/campaigns/delete/**",
                "api/v1/campaigns/total"
            };
}
