package node.axio.domain;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Embeddable
public class ModelYearBodyStyleId implements Serializable {
    private UUID modelYearId;
    private UUID bodyStyleId;

    public ModelYearBodyStyleId() { }
    public ModelYearBodyStyleId(UUID modelYearId, UUID bodyStyleId) {
        this.modelYearId = modelYearId;
        this.bodyStyleId = bodyStyleId;
    }

    public UUID getModelYearId() { return modelYearId; }
    public void setModelYearId(UUID modelYearId) { this.modelYearId = modelYearId; }
    public UUID getBodyStyleId() { return bodyStyleId; }
    public void setBodyStyleId(UUID bodyStyleId) { this.bodyStyleId = bodyStyleId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ModelYearBodyStyleId)) return false;
        ModelYearBodyStyleId other = (ModelYearBodyStyleId) o;
        return Objects.equals(modelYearId, other.modelYearId) &&
               Objects.equals(bodyStyleId, other.bodyStyleId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(modelYearId, bodyStyleId);
    }
}
