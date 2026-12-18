package pe.indiewave.dtos;

import java.util.List;

public record LoginResponseDTO(String token, String username, List<String> roles, long expiraEn) {}
