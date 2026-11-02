package br.com.vdb.ticket.ticketapi.adapter.in.web.mapper;

import br.com.vdb.ticket.ticketapi.adapter.in.web.dto.Summary;
import br.com.vdb.ticket.ticketapi.adapter.in.web.dto.TicketRequestDto;
import br.com.vdb.ticket.ticketapi.adapter.in.web.dto.TicketResponseDto;
import br.com.vdb.ticket.ticketapi.adapter.in.web.dto.security.TokenResponseDto;
import br.com.vdb.ticket.ticketapi.application.port.in.CreateTicketCommand;
import br.com.vdb.ticket.ticketapi.application.port.in.UpdateTicketCommand;
import br.com.vdb.ticket.ticketapi.domain.model.AuthToken;
import br.com.vdb.ticket.ticketapi.domain.model.Ticket;
import br.com.vdb.ticket.ticketapi.domain.model.TicketSummary;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

@Mapper
public interface TicketWebMapper {

    TicketWebMapper INSTANCE = Mappers.getMapper(TicketWebMapper.class);

    CreateTicketCommand toCreateCommand(TicketRequestDto dto);

    UpdateTicketCommand toUpdateCommand(TicketRequestDto dto);

    TicketResponseDto toResponseDto(Ticket ticket);

    Summary toSummary(TicketSummary summary);

    TokenResponseDto toTokenResponseDto(AuthToken token);

}
