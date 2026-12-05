package dev.carlosramosm.mybank.transfer.unit.mapper;

import dev.carlosramosm.mybank.transfer.dm.model.Account;
import dev.carlosramosm.mybank.transfer.mapper.AccountMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("AccountMapperTest")
class AccountMapperTest {

    private final AccountMapper mapper = Mappers.getMapper(AccountMapper.class);

    @Test
    @DisplayName("toDto maps amount to account balance")
    void toDto_mapsAmountToAccountBalance() {
        var account = new Account();
        account.setId(1);
        account.setNumber("12345678");
        account.setAmount(new BigDecimal("1500.50"));
        var response = mapper.toDto(account);
        assertThat(response).isNotNull();
        assertThat(response.getAccountBalance()).isEqualByComparingTo("1500.50");
        assertThat(response.getStatus()).isNull();
        assertThat(response.getErrors()).isEmpty();
    }

    @Test
    @DisplayName("toDto with null amount leaves balance null")
    void toDto_nullAmount_leavesBalanceNull() {
        var account = new Account();
        account.setNumber("12345678");
        var response = mapper.toDto(account);
        assertThat(response).isNotNull();
        assertThat(response.getAccountBalance()).isNull();
    }

    @Test
    @DisplayName("toDto with null source returns null")
    void toDto_nullSource_returnNull() {
        assertThat(mapper.toDto(null)).isNull();
    }
}
