package com.expertise.ebudget.budget.entity.recipe;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum RecipeStatus {

    /** Facture prévisionnelle calculée (Plafond × Score) */
    PREVISIONNEL("Prévisionnel"),

    /** Soumise pour validation STAS */
    EN_ATTENTE_STAS("En attente STAS"),

    /** Validée par STAS */
    VALIDEE_STAS("Validée STAS"),

    /** Transmise au Chef de centre pour validation */
    EN_ATTENTE_CHEF("En attente Chef de centre"),

    /** Validée par le Chef de centre */
    VALIDEE_CHEF("Validée Chef de centre"),

    /** En attente du paiement bancaire */
    EN_ATTENTE_PAIEMENT("En attente de paiement"),

    /** Paiement constaté par le Régisseur — solde bancaire mis à jour */
    PAIEMENT_CONSTATE("Paiement constaté");

    private final String label;

    /** Rétrocompatibilité : getStatus() retourne le label */
    public String getStatus() {
        return label;
    }

    public static RecipeStatus fromStatus(String status) {
        if (status == null) return PREVISIONNEL;
        // Support des anciennes valeurs
        if ("PENDING".equalsIgnoreCase(status))   return PREVISIONNEL;
        if ("VALIDATED".equalsIgnoreCase(status)) return PAIEMENT_CONSTATE;

        for (RecipeStatus s : RecipeStatus.values()) {
            if (s.name().equalsIgnoreCase(status) || s.label.equalsIgnoreCase(status)) {
                return s;
            }
        }
        throw new IllegalArgumentException("Statut inconnu : " + status);
    }
}
