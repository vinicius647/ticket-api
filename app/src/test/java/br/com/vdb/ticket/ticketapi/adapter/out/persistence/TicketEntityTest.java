package br.com.vdb.ticket.ticketapi.adapter.out.persistence;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TicketEntityTest {

    @Test
    void entitiesAreEqualWhenTheyHaveTheSameId() {
        var ticket = entity(1L, "VPN");

        assertThat(ticket).isEqualTo(ticket);
        assertThat(ticket).isEqualTo(entity(1L, "renamed"));
        assertThat(ticket).hasSameHashCodeAs(entity(1L, "renamed"));
        assertThat(ticket).isNotEqualTo(entity(2L, "VPN"));
        assertThat(ticket).isNotEqualTo(null);
        assertThat(ticket).isNotEqualTo("VPN");
    }

    private static TicketEntity entity(Long id, String name) {
        var entity = new TicketEntity();
        entity.setId(id);
        entity.setName(name);
        return entity;
    }

}
