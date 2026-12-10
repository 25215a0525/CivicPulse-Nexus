package com.civicpulse.dto;

import com.civicpulse.entity.CitizenService;

public record CitizenServiceResponse(Long id, String name, String category, String description, String turnaround, String icon) {
    public static CitizenServiceResponse from(CitizenService service) {
        return new CitizenServiceResponse(service.getId(), service.getName(), service.getCategory(), service.getDescription(), service.getTurnaround(), service.getIcon());
    }
}
