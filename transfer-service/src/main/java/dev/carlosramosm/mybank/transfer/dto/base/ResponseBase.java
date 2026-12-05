package dev.carlosramosm.mybank.transfer.dto.base;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class ResponseBase extends BaseDto {

    @JsonProperty(
        value = "status",
        required = true,
        index = 0
    )
    private String status;

    @JsonInclude(JsonInclude.Include.ALWAYS)
    @JsonProperty(
        value = "errors",
        index = 1
    )
    private List<String> errors = new ArrayList<>();
}
