package pe.edu.utp.techlab_web.security.dto;

public record TokenResponse(
                String access_token,
                String token_type,
                long expires_in) {
}