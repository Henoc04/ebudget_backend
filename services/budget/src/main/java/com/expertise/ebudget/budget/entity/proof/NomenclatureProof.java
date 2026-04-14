package com.expertise.ebudget.budget.entity.proof;

import com.expertise.ebudget.budget.entity.nomenclature.Nomenclature;
import com.fasterxml.jackson.annotation.JsonIgnore;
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
public class NomenclatureProof {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @ManyToMany(fetch = FetchType.LAZY, cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinTable(
            name = "nomenclature_proof_mapping",
            joinColumns = @JoinColumn(name = "proof_id"),
            inverseJoinColumns = @JoinColumn(name = "nomenclature_id")
    )
    @JsonIgnore
    @Builder.Default
    private List<Nomenclature> nomenclatures = new ArrayList<>();

    /**
     * Helper method to add a nomenclature to this proof
     * Synchronizes both sides of the bidirectional relationship
     */
    public void addNomenclature(Nomenclature nomenclature) {
        if (this.nomenclatures == null) {
            this.nomenclatures = new ArrayList<>();
        }
        if (!this.nomenclatures.contains(nomenclature)) {
            this.nomenclatures.add(nomenclature);
            // Synchronize the inverse side
            if (nomenclature.getNomenclatureProofs() == null) {
                nomenclature.setNomenclatureProofs(new ArrayList<>());
            }
            if (!nomenclature.getNomenclatureProofs().contains(this)) {
                nomenclature.getNomenclatureProofs().add(this);
            }
        }
    }

    /**
     * Helper method to remove a nomenclature from this proof
     * Synchronizes both sides of the bidirectional relationship
     */
    public void removeNomenclature(Nomenclature nomenclature) {
        if (this.nomenclatures != null) {
            this.nomenclatures.remove(nomenclature);
            // Synchronize the inverse side
            if (nomenclature.getNomenclatureProofs() != null) {
                nomenclature.getNomenclatureProofs().remove(this);
            }
        }
    }

    /**
     * Helper method to clear all nomenclatures
     */
    public void clearNomenclatures() {
        if (this.nomenclatures != null) {
            this.nomenclatures.clear();
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NomenclatureProof that = (NomenclatureProof) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        // Use a constant hashCode for consistency with equals when id is null
        return getClass().hashCode();
    }
}
