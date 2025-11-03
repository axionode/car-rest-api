package node.axio.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "model_year_body_style")
public class ModelYearBodyStyle {
    @EmbeddedId
    private ModelYearBodyStyleId id = new ModelYearBodyStyleId();

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("modelYearId")
    @JoinColumn(name = "model_year_id", nullable = false)
    private ModelYear modelYear;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("bodyStyleId")
    @JoinColumn(name = "body_style_id", nullable = false)
    private BodyStyle bodyStyle;

    protected ModelYearBodyStyle() { }

    public ModelYearBodyStyle(ModelYear modelYear, BodyStyle bodyStyle) {
        this.modelYear = modelYear;
        this.bodyStyle = bodyStyle;
        this.id = new ModelYearBodyStyleId(modelYear.getId(), bodyStyle.getId());
    }

    public ModelYearBodyStyleId getId() { return id; }
    public void setId(ModelYearBodyStyleId id) { this.id = id; }
    public ModelYear getModelYear() { return modelYear; }
    public void setModelYear(ModelYear modelYear) { this.modelYear = modelYear; }
    public BodyStyle getBodyStyle() { return bodyStyle; }
    public void setBodyStyle(BodyStyle bodyStyle) { this.bodyStyle = bodyStyle; }
}
