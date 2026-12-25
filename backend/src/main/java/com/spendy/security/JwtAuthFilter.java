package com.spendy.security;

import com.spendy.common.api.ErrorCode;
import com.spendy.user.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

/** Verifies the Bearer token and populates the SecurityContext (or 401 envelope). */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {
    private final JwtService jwtService;
    private final UserRepository users;

    public JwtAuthFilter(JwtService jwtService, UserRepository users) {
        this.jwtService = jwtService;
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String auth = req.getHeader("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            try {
                UUID userId = jwtService.verify(auth.substring(7));
                if (users.findById(userId).isPresent()) {
                    var authentication = new UsernamePasswordAuthenticationToken(userId, null, List.of());
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            } catch (io.jsonwebtoken.ExpiredJwtException e) {
                writeError(res, 401, ErrorCode.TOKEN_EXPIRED, "Session expired, please sign in again");
                return;
            } catch (Exception e) {
                writeError(res, 401, ErrorCode.UNAUTHENTICATED, "Please sign in to continue");
                return;
            }
        }
        chain.doFilter(req, res);
    }

    private void writeError(HttpServletResponse res, int status, ErrorCode code, String message) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json");
        res.getWriter().write("{\"status\":" + status + ",\"code\":\"" + code.name()
            + "\",\"message\":\"" + message + "\"}");
    }
}
