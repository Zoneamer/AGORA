package fr.ensta.agora.ui.gui;

import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/**
 * Panneau du bas : quatre tableaux (transactions, ordres du pas, alertes, membres).
 * <p>
 * Les transactions et les alertes sont affichées de la plus récente à la plus ancienne.
 * Le carnet d'ordres est vidé par Agora à la fin de chaque pas : l'onglet « Ordres du pas » montre donc
 * les ordres qui ont participé aux transactions du dernier pas, avec la quantité restante après appariement.
 */
public final class PanneauMarche extends TabPane {

    private final TableView<Instantane.VueTransaction> tableTransactions = new TableView<>();
    private final TableView<Instantane.VueOrdre> tableOrdres = new TableView<>();
    private final TableView<Instantane.VueAlerte> tableAlertes = new TableView<>();
    private final TableView<Instantane.VueMembre> tableMembres = new TableView<>();

    private final Tab ongletTransactions = new Tab();
    private final Tab ongletOrdres = new Tab();
    private final Tab ongletAlertes = new Tab();
    private final Tab ongletMembres = new Tab();

    /** Crée les quatre onglets, vides. */
    public PanneauMarche() {
        setTabClosingPolicy(TabClosingPolicy.UNAVAILABLE);

        configurerTransactions();
        configurerOrdres();
        configurerAlertes();
        configurerMembres();

        ongletTransactions.setContent(tableTransactions);
        ongletOrdres.setContent(tableOrdres);
        ongletAlertes.setContent(tableAlertes);
        ongletMembres.setContent(tableMembres);
        getTabs().addAll(ongletTransactions, ongletOrdres, ongletAlertes, ongletMembres);
        titrer(0, 0, 0, 0);
    }

    /**
     * Remplit les tableaux avec le dernier état.
     *
     * @param instantane le dernier état publié
     */
    public void afficher(Instantane instantane) {
        List<Instantane.VueTransaction> transactions = new ArrayList<>(instantane.transactions());
        Collections.reverse(transactions);
        List<Instantane.VueAlerte> alertes = new ArrayList<>(instantane.alertes());
        Collections.reverse(alertes);

        tableTransactions.getItems().setAll(transactions);
        tableOrdres.getItems().setAll(instantane.ordres());
        tableAlertes.getItems().setAll(alertes);
        tableMembres.getItems().setAll(instantane.membres());
        titrer(transactions.size(), instantane.ordres().size(), alertes.size(), instantane.membres().size());
    }

    private void titrer(int transactions, int ordres, int alertes, int membres) {
        ongletTransactions.setText(I18n.t("marche.onglet_transactions", transactions));
        ongletOrdres.setText(I18n.t("marche.onglet_ordres", ordres));
        ongletAlertes.setText(I18n.t("marche.onglet_alertes", alertes));
        ongletMembres.setText(I18n.t("marche.onglet_membres", membres));
    }

    private void configurerTransactions() {
        tableTransactions.getColumns().add(colonne("col.id", Instantane.VueTransaction::id));
        tableTransactions.getColumns().add(colonne("col.date", t -> Formats.instantCourt(t.instant())));
        tableTransactions.getColumns().add(colonne("col.vendeur", Instantane.VueTransaction::vendeur));
        tableTransactions.getColumns().add(colonne("col.acheteur", Instantane.VueTransaction::acheteur));
        tableTransactions.getColumns().add(colonne("col.injecte", t -> Formats.kwh(t.injecteKwh())));
        tableTransactions.getColumns().add(colonne("col.livre", t -> Formats.kwh(t.livreKwh())));
        tableTransactions.getColumns().add(colonne("col.pertes", t -> Formats.kwh(t.pertesKwh())));
        tableTransactions.getColumns().add(colonne("col.statut", t -> I18n.t("statut." + t.statut().name())));
        tableTransactions.getColumns().add(colonne("col.paye", t -> Formats.euros(t.paye())));
        tableTransactions.getColumns().add(colonne("col.recu", t -> Formats.euros(t.recu())));
        tableTransactions.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        tableTransactions.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(Instantane.VueTransaction t, boolean vide) {
                super.updateItem(t, vide);
                getStyleClass().removeAll("ligne-ok", "ligne-rejet");
                if (!vide && t != null) {
                    String statut = t.statut().name();
                    if ("EXECUTEE".equals(statut)) {
                        getStyleClass().add("ligne-ok");
                    } else if ("REJETEE_RESEAU".equals(statut)) {
                        getStyleClass().add("ligne-rejet");
                    }
                }
            }
        });
    }

    private void configurerOrdres() {
        tableOrdres.getColumns().add(colonne("col.id", Instantane.VueOrdre::id));
        tableOrdres.getColumns().add(colonne("col.type", o -> I18n.t("type." + o.type().name())));
        tableOrdres.getColumns().add(colonne("col.membre", Instantane.VueOrdre::membre));
        tableOrdres.getColumns().add(colonne("col.zone", Instantane.VueOrdre::zone));
        tableOrdres.getColumns().add(colonne("col.quantite", o -> Formats.kwh(o.initialKwh())));
        tableOrdres.getColumns().add(colonne("col.restant", o -> Formats.kwh(o.restantKwh())));
        tableOrdres.getColumns().add(colonne("col.prix_limite", o -> Formats.euros(o.prixLimite())));
        tableOrdres.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
    }

    private void configurerAlertes() {
        tableAlertes.getColumns().add(colonne("col.date", a -> Formats.instantCourt(a.instant())));
        tableAlertes.getColumns().add(colonne("col.type_alerte", a -> I18n.t("alerte." + a.type().name())));
        tableAlertes.getColumns().add(colonne("col.zone", Instantane.VueAlerte::zone));
        tableAlertes.getColumns().add(colonne("col.message", Instantane.VueAlerte::message));
        tableAlertes.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        tableAlertes.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(Instantane.VueAlerte a, boolean vide) {
                super.updateItem(a, vide);
                getStyleClass().removeAll("ligne-rejet", "ligne-attention");
                if (!vide && a != null) {
                    getStyleClass().add("SURCHARGE".equals(a.type().name()) ? "ligne-rejet" : "ligne-attention");
                }
            }
        });
    }

    private void configurerMembres() {
        tableMembres.getColumns().add(colonne("col.id", Instantane.VueMembre::id));
        tableMembres.getColumns().add(colonne("col.nom", Instantane.VueMembre::nom));
        tableMembres.getColumns().add(colonne("col.categorie", Instantane.VueMembre::categorie));
        tableMembres.getColumns().add(colonne("col.zone", Instantane.VueMembre::zone));
        tableMembres.getColumns().add(colonne("col.bilan", m -> Formats.kwhSigne(m.bilanKwh())));
        tableMembres.getColumns().add(colonne("col.solde", m -> Formats.euros(m.solde())));
        tableMembres.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
    }

    /** Crée une colonne dont l'en-tête suit la langue et dont la valeur est extraite de la ligne. */
    private static <T> TableColumn<T, String> colonne(String cleEntete, Function<T, String> valeur) {
        TableColumn<T, String> colonne = new TableColumn<>();
        colonne.textProperty().bind(I18n.lier(cleEntete));
        colonne.setCellValueFactory(cellule -> new SimpleStringProperty(valeur.apply(cellule.getValue())));
        return colonne;
    }
}
