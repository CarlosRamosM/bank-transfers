package dev.carlosramosm.mybank.transfer.mapper;

import dev.carlosramosm.mybank.transfer.dm.model.Transaction;
import dev.carlosramosm.mybank.transfer.dto.TransferRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(
    unmappedTargetPolicy = ReportingPolicy.IGNORE,
    componentModel = "spring"
)
public interface TransactionMapper {

    /**
     * Converts a DTO object to an Entity object.
     *
     * @param source TransferRequest
     * @return Transaction
     */
    @Mapping(target = "purpose", source = "description")
    Transaction toEntity(final TransferRequest source);
}
