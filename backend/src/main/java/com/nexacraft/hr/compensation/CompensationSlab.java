package com.nexacraft.hr.compensation;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "compensation_slabs")
public class CompensationSlab {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "compensation_structure_id", nullable = false)
    private CompensationStructure structure;

    @Column(name = "slab_order", nullable = false)
    private int slabOrder;

    @Column(name = "min_units", nullable = false)
    private int minUnits;

    @Column(name = "max_units")
    private Integer maxUnits;

    @Column(name = "rate_per_unit", nullable = false, precision = 14, scale = 2)
    private BigDecimal ratePerUnit;

    @Column(name = "fixed_bonus", precision = 14, scale = 2)
    private BigDecimal fixedBonus = BigDecimal.ZERO;

    @Column(length = 120)
    private String label;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public CompensationStructure getStructure() { return structure; }
    public void setStructure(CompensationStructure structure) { this.structure = structure; }
    public int getSlabOrder() { return slabOrder; }
    public void setSlabOrder(int slabOrder) { this.slabOrder = slabOrder; }
    public int getMinUnits() { return minUnits; }
    public void setMinUnits(int minUnits) { this.minUnits = minUnits; }
    public Integer getMaxUnits() { return maxUnits; }
    public void setMaxUnits(Integer maxUnits) { this.maxUnits = maxUnits; }
    public BigDecimal getRatePerUnit() { return ratePerUnit; }
    public void setRatePerUnit(BigDecimal ratePerUnit) { this.ratePerUnit = ratePerUnit; }
    public BigDecimal getFixedBonus() { return fixedBonus; }
    public void setFixedBonus(BigDecimal fixedBonus) { this.fixedBonus = fixedBonus; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
}
