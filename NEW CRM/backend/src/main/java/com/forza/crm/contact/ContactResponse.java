package com.forza.crm.contact;

import java.time.Instant;
import java.util.UUID;

public record ContactResponse(UUID id, String firstName, String lastName, String fullName, String email,
    String phone, String jobTitle, String source, ContactStatus status, String notes,
    UUID companyId, String companyName, String assignedUserSubject, Instant createdAt, Instant updatedAt) {
    public static ContactResponse from(Contact contact) {
        return new ContactResponse(contact.getId(), contact.getFirstName(), contact.getLastName(),
            contact.getFirstName() + " " + contact.getLastName(), contact.getEmail(), contact.getPhone(),
            contact.getJobTitle(), contact.getSource(), contact.getStatus(), contact.getNotes(),
            contact.getCompany() == null ? null : contact.getCompany().getId(),
            contact.getCompany() == null ? null : contact.getCompany().getName(), contact.getAssignedUserSubject(),
            contact.getCreatedAt(), contact.getUpdatedAt());
    }
}
