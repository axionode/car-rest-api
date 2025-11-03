package node.axio.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "source_record")
public class SourceRecord {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "model_year_id")
    private ModelYear modelYear;

    @Column(nullable = false)
    private String source;

    private String sourceObjectId;
    private String rawMake;
    private String rawModel;
    private String rawYear;
    private String rawCategory;
    private String rowHash;
    private String fileName;

    @Column(nullable = false)
    private Instant importedAt;

    protected SourceRecord() { }

    public SourceRecord(UUID id) {
        this.id = id;
        this.importedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public ModelYear getModelYear() { return modelYear; }
    public void setModelYear(ModelYear modelYear) { this.modelYear = modelYear; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getSourceObjectId() { return sourceObjectId; }
    public void setSourceObjectId(String sourceObjectId) { this.sourceObjectId = sourceObjectId; }
    public String getRawMake() { return rawMake; }
    public void setRawMake(String rawMake) { this.rawMake = rawMake; }
    public String getRawModel() { return rawModel; }
    public void setRawModel(String rawModel) { this.rawModel = rawModel; }
    public String getRawYear() { return rawYear; }
    public void setRawYear(String rawYear) { this.rawYear = rawYear; }
    public String getRawCategory() { return rawCategory; }
    public void setRawCategory(String rawCategory) { this.rawCategory = rawCategory; }
    public String getRowHash() { return rowHash; }
    public void setRowHash(String rowHash) { this.rowHash = rowHash; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public Instant getImportedAt() { return importedAt; }
    public void setImportedAt(Instant importedAt) { this.importedAt = importedAt; }
}
