package com.kltn.school_hrm.shared.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@Configuration
@EnableMethodSecurity // bật @PreAuthorize ở tầng method
@RequiredArgsConstructor
public class SecurityConfig {

	private final JwtAuthFilter jwtAuthFilter;

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http
				.csrf(csrf -> csrf.disable()) // REST API dùng Stateless JWT
				.sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.exceptionHandling(ex -> ex
						.authenticationEntryPoint((req, res, authException) -> {
							res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
							res.setContentType("application/json;charset=UTF-8");
							res.getWriter().write("{\"status\":401,\"message\":\"Vui lòng đăng nhập để truy cập tài nguyên này\"}");
						})
						.accessDeniedHandler((req, res, accessDeniedException) -> {
							res.setStatus(HttpServletResponse.SC_FORBIDDEN);
							res.setContentType("application/json;charset=UTF-8");
							res.getWriter().write("{\"status\":403,\"message\":\"Bạn không có quyền thực hiện thao tác này\"}");
						}))
				.authorizeHttpRequests(auth -> auth
						// 1. Public Auth & Device Webhook / Browser Download / Image endpoints
						.requestMatchers(HttpMethod.POST, "/api/v1/users/login", "/api/v1/auth/login",
								"/api/v1/attendance/scan-face").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/v1/employees/face-image/**",
								"/api/v1/contracts/*/image",
								"/api/v1/timetables/import/template").permitAll()
						// 2. Thymeleaf HTML views & Static assets (dữ liệu thật được tải qua API có JWT)
						.requestMatchers("/", "/login", "/employees/**", "/departments/**", "/positions/**",
								"/attendance/**", "/leaves/**", "/payroll/**", "/contracts/**", "/teaching/**",
								"/scheduling/**", "/scheduling",
								"/css/**", "/js/**", "/images/**", "/webjars/**", "/favicon.ico", "/error")
						.permitAll()
						// 3. Toàn bộ REST API khác bắt buộc phải xác thực JWT
						.anyRequest().authenticated())
				.addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
		return http.build();
	}

}
