package br.com.vdb.ticket.ticketapi.adapter.out.persistence;

import br.com.vdb.ticket.ticketapi.domain.model.Ticket;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

@Mapper
public interface TicketPersistenceMapper {

    TicketPersistenceMapper INSTANCE = Mappers.getMapper(TicketPersistenceMapper.class);

    Ticket toDomain(TicketEntity entity);

    TicketEntity toEntity(Ticket ticket);

}
