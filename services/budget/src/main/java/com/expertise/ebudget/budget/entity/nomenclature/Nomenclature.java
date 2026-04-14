package com.expertise.ebudget.budget.entity.nomenclature;

import com.expertise.ebudget.budget.entity.proof.NomenclatureProof;
import com.expertise.ebudget.budget.entity.subActivity.SubActivity;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
@Entity
public class Nomenclature {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Integer code;

    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @OneToMany(mappedBy = "nomenclature")
    private List<SubActivity> subActivities;

    @ManyToOne
    @JoinColumn(name = "category_id")
    private Category category;

    @ManyToMany(mappedBy = "nomenclatures", fetch = FetchType.LAZY)
    @org.hibernate.annotations.BatchSize(size = 20)
    @Builder.Default
    private List<NomenclatureProof> nomenclatureProofs = new ArrayList<>();

    /**
     * Helper method to add a proof to this nomenclature
     * Synchronizes both sides of the bidirectional relationship
     */
    public void addProof(NomenclatureProof proof) {
        if (this.nomenclatureProofs == null) {
            this.nomenclatureProofs = new ArrayList<>();
        }
        if (!this.nomenclatureProofs.contains(proof)) {
            this.nomenclatureProofs.add(proof);
            // Synchronize the owning side
            if (proof.getNomenclatures() == null) {
                proof.setNomenclatures(new ArrayList<>());
            }
            if (!proof.getNomenclatures().contains(this)) {
                proof.getNomenclatures().add(this);
            }
        }
    }

    /**
     * Helper method to remove a proof from this nomenclature
     * Synchronizes both sides of the bidirectional relationship
     */
    public void removeProof(NomenclatureProof proof) {
        if (this.nomenclatureProofs != null) {
            this.nomenclatureProofs.remove(proof);
            // Synchronize the owning side
            if (proof.getNomenclatures() != null) {
                proof.getNomenclatures().remove(this);
            }
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Nomenclature that = (Nomenclature) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        // Use a constant hashCode for consistency with equals when id is null
        return getClass().hashCode();
    }
}
