package dev.carlosramosm.mybank.transfer.mapper;

import dev.carlosramosm.mybank.transfer.dm.model.Account;
import dev.carlosramosm.mybank.transfer.dto.AccountBalanceResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(
    unmappedTargetPolicy = ReportingPolicy.IGNORE,
    componentModel = "spring"
)
public interface AccountMapper {

    @Mapping(target = "accountBalance", source = "amount")
    AccountBalanceResponse toDto(final Account resource);
}
