package com.cs7.hcm.people.contact;

import com.fasterxml.jackson.annotation.JsonProperty;

/** JSON bodies returned by the contacts API. */
final class ContactResponses {

    private ContactResponses() {}

    record Summary(
            int id,
            @JsonProperty("relative_name") String relativeName,
            String kinship,
            ContactType type,
            String value,
            String note,
            @JsonProperty("is_primary") boolean isPrimary) {
        static Summary of(PersonContact c) {
            return new Summary(
                    c.getId(), c.getRelativeName(), c.getKinship(), c.getType(), c.getValue(), c.getNote(),
                    c.isPrimary());
        }
    }
}
