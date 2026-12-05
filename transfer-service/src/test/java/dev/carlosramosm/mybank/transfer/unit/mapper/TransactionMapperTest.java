package dev.carlosramosm.mybank.transfer.unit.mapper;

import dev.carlosramosm.mybank.transfer.dto.TransferRequest;
import dev.carlosramosm.mybank.transfer.mapper.TransactionMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("TransactionMapperTest")
class TransactionMapperTest {

    private final TransactionMapper mapper = Mappers.getMapper(TransactionMapper.class);

    @Test
    @DisplayName("toEntity maps amount and description to purpose")
    void toEntity_mapsAmountAndPurpose() {
        var request = new TransferRequest(new BigDecimal("250.75"), "USD", "12345678", "87654321", "Rent payment");
        var transaction = mapper.toEntity(request);
        assertThat(transaction).isNotNull();
        assertThat(transaction.getAmount()).isEqualByComparingTo(new BigDecimal("250.75"));
        assertThat(transaction.getPurpose()).isEqualTo("Rent payment");
    }

    @Test
    @DisplayName("toEntity leaves fields set by the service unmapped")
    void toEntity_leavesServiceFieldsUnmapped() {
        var request = new TransferRequest(new BigDecimal("100"), "USD", "12345678", "87654321", "Groceries");
        var transaction = mapper.toEntity(request);
        assertThat(transaction.getId()).isNull();
        assertThat(transaction.getTaxCollected()).isNull();
        assertThat(transaction.getCreatedAt()).isNull();
        assertThat(transaction.getAccount()).isNull();
        assertThat(transaction.getBeneficiary()).isNull();
    }

    @Test
    @DisplayName("toEntity with null source returns null")
    void toEntity_nullSource_returnNull() {
        assertThat(mapper.toEntity(null)).isNull();
    }
}
