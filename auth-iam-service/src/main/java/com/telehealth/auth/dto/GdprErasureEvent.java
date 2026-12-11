package com.telehealth.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GdprErasureEvent {
    private String realUserId;
    private String role;
    private List<String> pseudonyms;
}
