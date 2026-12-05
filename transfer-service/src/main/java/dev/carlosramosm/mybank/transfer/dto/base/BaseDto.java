package dev.carlosramosm.mybank.transfer.dto.base;

import dev.carlosramosm.mybank.transfer.util.JsonUtil;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import tools.jackson.databind.JsonNode;

import java.io.Serial;
import java.io.Serializable;

@NoArgsConstructor
public abstract class BaseDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    public int hashCode() {
        return HashCodeBuilder.reflectionHashCode(this);
    }

    public boolean equals(final Object obj) {
        return obj != null && this.getClass() == obj.getClass() && EqualsBuilder.reflectionEquals(this, obj, false);
    }

    public String toString() {
        return ToStringBuilder.reflectionToString(this, ToStringStyle.JSON_STYLE);
    }

    public JsonNode asJson() {
        return JsonUtil.mapper().valueToTree(this);
    }
}
