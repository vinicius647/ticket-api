package br.com.vdb.ticket.ticketapi.adapter.in.web.dto;

import java.util.Map;

public record ErrorResponseDto(String title, String message,
                               Map<String, String> fieldErrors) {

    public ErrorResponseDto(String title, String message) {
        this(title, message, Map.of());
    }
}
