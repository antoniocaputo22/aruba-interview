package it.aruba.receiptservice.dto;

import java.util.UUID;

public record OrganizationAbilitationDTO(
    UUID organizationId, Boolean enabled, Boolean eligibility) {}
