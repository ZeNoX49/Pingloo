package com.dbeditor.controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.dbeditor.MainApp;
import com.dbeditor.controller.modifier.Visual;
import com.dbeditor.manager.Singleton;
import com.dbeditor.manager.ThemeManager;
import com.dbeditor.model.DatabaseSchema;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextField;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

public class CanvasController implements Visual {

    // private static final DbManager D_M = Singleton.getInstance(DbManager.class);
    private static final ThemeManager T_M = Singleton.getInstance(ThemeManager.class);
    // private static final FileManager F_M = Singleton.getInstance(FileManager.class);

    @FXML private ToolBar toolBar;
    // @FXML private Menu mOpenFile, mOpenDb;
    // @FXML private Menu mSaveFile, mSaveDb;
    // @FXML private MenuButton mbDatabase;
    @FXML private TextField tfDbName;
    @FXML private Region spacer1, spacer2;
    @FXML private MenuItem miLightTheme, miDarkTheme, miPersoTheme;
    @FXML private Label appNameLabel;
    @FXML private StackPane spPane;

    private DatabaseSchema schema;
    private List<ViewController> views;
    // private Map<DbType, Menu> menuOpenDb;
    // private Map<DbType, Menu> menuSaveDb;

    @FXML
    private void initialize() {
        this.schema = new DatabaseSchema("");

        this.views = new ArrayList<>();
        // this.menuOpenDb = new HashMap<>();
        // this.menuSaveDb = new HashMap<>();

        // for (DbType type : DbType.values()) {
        //     if (type.equals(DbType.MsSql) || type.equals(DbType.PostgreSql) || type.equals(DbType.Oracle)) {
        //         continue;
        //     }
        //     this.createMenuItemOpenFile(type);
        //     this.createMenuItemOpenDb(type);
        //     this.createMenuItemSaveFile(type);
        //     this.createMenuItemSaveDb(type);
        //     this.createMenuItemDatabse(type);
        // }

        this.miLightTheme.setOnAction(e -> this.changeTheme(ThemeManager.ThemeType.LIGHT));
        this.miDarkTheme.setOnAction(e -> this.changeTheme(ThemeManager.ThemeType.DARK));
        this.miPersoTheme.setOnAction(e -> this.changeTheme(ThemeManager.ThemeType.PERSO));

        this.tfDbName.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (!isFocused && this.schema != null) {
                this.schema.name = this.tfDbName.getText();
            }
        });

        HBox.setHgrow(this.spacer1, Priority.ALWAYS);
        HBox.setHgrow(this.spacer2, Priority.ALWAYS);

        this.createBaseView();

        this.updateStyle();
    }

    private void createBaseView() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/view.fxml"));
            ViewController controller = new ViewController(ViewType.MCD, () -> this.schema); // TODO: ancienne version -> (this.spPane, pane, ViewType.MCD, (view) -> this.views.add(view), () -> this.sync())
            loader.setController(controller);
            Pane pane = loader.load();

            this.views.add(controller);

            pane.setMinSize(0, 0);
            pane.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

            this.spPane.getChildren().add(pane);
        } catch (IOException e) {
            System.err.println("Une erreur est survenue lors de la création du visuel");
            e.printStackTrace();
        }
    }

    // private void sync() {
    //     for (ViewController vc : this.views) {
    //         vc.open();
    //     }
    // }

    private void changeTheme(ThemeManager.ThemeType themeType) {
        T_M.changeTheme(themeType);
        this.updateStyle();
    }

    @Override
    public void updateStyle() {
        this.spPane.setStyle("-fx-background-color: " + T_M.getCurrentTheme().getBackgroundColor() + ";");

        this.toolBar.setStyle(
                "-fx-background-color: " + T_M.getCurrentTheme().getToolbarColor() + ";"
                + "-fx-border-color: " + T_M.getCurrentTheme().getToolbarBorderColor() + ";"
                + "-fx-border-width: 0 0 1 0;"
        );

        this.appNameLabel.setStyle("-fx-text-fill: " + T_M.getCurrentTheme().getTextColor() + ";");

        for (ViewController v : this.views) {
            v.updateStyle();
        }
    }

    // @Override
    // public void updateType() {
    //     for (ViewController v : this.views) {
    //         v.updateType();
    //     }
    // }

    @FXML
    void openPersoThemeParameter(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(MainApp.class.getResource("/fxml/parameter/theme.fxml"));
            Scene scene = new Scene(loader.load());

            Stage modalStage = new Stage();
            modalStage.setTitle("Thème personelle - paramètre");
            modalStage.initModality(Modality.APPLICATION_MODAL);
            modalStage.initStyle(StageStyle.UTILITY);
            modalStage.setResizable(false);

            modalStage.setOnCloseRequest(e -> this.updateStyle());

            modalStage.setScene(scene);
            modalStage.showAndWait();
        } catch (IOException e) {
            System.err.println("Erreur de chargement de la scène : theme.fxml");
            e.printStackTrace();
        }
    }

    // /**
    //  * Permet de charger un DatabaseSchema dans toutes les vues
    //  */
    // private void open(DatabaseSchema schema) {
    //     if (schema != null) {
    //         MainApp.schema = schema;
    //         this.tfDbName.setText(schema.name);

    //         for (ViewController v : this.views) {
    //             v.open();
    //         }
    //     }
    // }

    // /**
    //  * Creér un Menu Item pour mOpenFile
    //  *
    //  * @param type
    //  */
    // private void createMenuItemOpenFile(DbType type) {
    //     MenuItem mi = new MenuItem(type.toString());
    //     mi.setOnAction(e -> {
    //         FileChooser fileChooser = new FileChooser();
    //         fileChooser.setTitle("Ouvrir une base de données");
    //         fileChooser.getExtensionFilters().add(
    //                 new FileChooser.ExtensionFilter("Fichiers " + type.toString(), "*.sql")
    //         );

    //         this.open(F_M.openDatabase(fileChooser, D_M.getSqlParser(type)));
    //     });
    //     this.mOpenFile.getItems().add(mi);
    // }

    // private Menu getMenuOpenDb(DbType type) {
    //     Menu menu = this.menuOpenDb.get(type);
    //     if (menu == null) {
    //         menu = new Menu(type.toString());
    //         this.mOpenDb.getItems().add(menu);
    //         this.menuOpenDb.put(type, menu);
    //     }
    //     return menu;
    // }

    // /**
    //  * Creér un Menu Item pour mOpenDb
    //  *
    //  * @param type
    //  */
    // private void createMenuItemOpenDb(DbType type) {
    //     Menu menu = this.getMenuOpenDb(type);

    //     this.createMenuItemParameterDb(menu, type);

    //     for (String dbName : D_M.getSqlTypeDatabases(type)) {
    //         MenuItem mi = new MenuItem(dbName);
    //         mi.setOnAction(e -> {
    //             this.open(D_M.getSqlDb(type).loadDb(dbName));
    //         });
    //         menu.getItems().add(mi);
    //     }
    // }

    // /**
    //  * Creér un Menu Item pour mSaveFile
    //  *
    //  * @param type
    //  */
    // private void createMenuItemSaveFile(DbType type) {
    //     MenuItem mi = new MenuItem(type.toString());
    //     mi.setOnAction(e -> {
    //         FileChooser fileChooser = new FileChooser();
    //         fileChooser.setTitle("Sauvegarder le fichier");
    //         fileChooser.getExtensionFilters().add(
    //                 new FileChooser.ExtensionFilter("Fichiers SQL", "*.sql")
    //         );
    //         fileChooser.setInitialFileName("export.sql");

    //         F_M.exportSQL(fileChooser, MainApp.schema, D_M.getSqlExporter(type));
    //     });
    //     this.mSaveFile.getItems().add(mi);
    // }

    // private Menu getMenuSaveDb(DbType type) {
    //     Menu menu = this.menuSaveDb.get(type);
    //     if (menu == null) {
    //         menu = new Menu(type.toString());
    //         this.mSaveDb.getItems().add(menu);
    //         this.menuSaveDb.put(type, menu);
    //     }
    //     return menu;
    // }

    // /**
    //  * Creér un Menu Item pour mSaveDb
    //  *
    //  * @param type
    //  */
    // private void createMenuItemSaveDb(DbType type) {
    //     Menu menu = this.getMenuSaveDb(type);

    //     this.createMenuItemParameterDb(menu, type);

    //     for (String dbName : D_M.getSqlTypeDatabases(type)) {
    //         MenuItem mi = new MenuItem(dbName);
    //         mi.setOnAction(e -> {
    //             boolean good = D_M.getSqlDb(type).executeSqlScript(D_M.getSqlExporter(type).createSql(MainApp.schema));
    //             if (good) {
    //                 CanvasController.showWarningAlert("Maj effectué", "La mise à jour de la bdd a été effectué");
    //             } else {
    //                 CanvasController.showWarningAlert("Erreur", "Une erreur est survenu lors de la mise à jour de la bdd");
    //             }
    //         });
    //         menu.getItems().add(mi);
    //     }
    // }

    // /**
    //  * Creér un Menu Item pour mDatabase
    //  *
    //  * @param type
    //  */
    // private void createMenuItemDatabse(DbType type) {
    //     MenuItem mi = new MenuItem(type.toString());
    //     mi.setOnAction(e -> {
    //         MainApp.schema.type = type;
    //         this.updateType();
    //     });
    //     this.mbDatabase.getItems().add(mi);
    // }

    // /**
    //  *
    //  */
    // private void createMenuItemParameterDb(Menu menu, DbType type) {
    //     menu.getItems().clear();

    //     ImageView img = new ImageView(new Image(MainApp.class.getResource("/img/parametre.png").toString(), 15, 15, true, true));
    //     MenuItem mip = new MenuItem("", img);

    //     mip.setOnAction(e -> {
    //         try {
    //             FXMLLoader loader = new FXMLLoader(MainApp.class.getResource("/fxml/parameter/dbParam.fxml"));
    //             Scene scene = new Scene(loader.load());

    //             Stage modalStage = new Stage();
    //             modalStage.setTitle("db paramètre");
    //             modalStage.initModality(Modality.APPLICATION_MODAL);
    //             modalStage.initStyle(StageStyle.UTILITY);
    //             modalStage.setResizable(false);

    //             modalStage.setOnCloseRequest(ev -> {
    //                 this.createMenuItemOpenDb(type);
    //                 this.createMenuItemSaveDb(type);
    //             });

    //             modalStage.setScene(scene);
    //             modalStage.showAndWait();
    //         } catch (IOException ioe) {
    //             LOGGER.log(Level.SEVERE, "Erreur de chargement de la scène : dbParam.fxml", ioe);
    //         }
    //     });
    //     menu.getItems().add(mip);
    // }

    /**
     * Affiche une alerte "warning"
     */
    public static void showWarningAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Affiche une alerte "confirmation"
     */
    public static boolean showConfirmationAlert(String title, String header, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(message);

        Optional<ButtonType> result = alert.showAndWait();
        return (result.isPresent() && result.get() == ButtonType.OK);
    }

    public static void setSheetStyle(Sheet sheet) {
        Theme theme = T_M.getCurrentTheme();
        sheet.setGridStyle("-fx-background-color: " + theme.getBackgroundColor() + "; -fx-stroke: " + theme.getBorderColor());
        sheet.setHeaderStyle("-fx-background-color: " + theme.getHeaderColor() + "; -fx-text-fill: " + theme.getTextColor());
        sheet.setCellStyle("-fx-background-color: " + theme.getCardColor() + "80; -fx-text-fill: " + theme.getTextColor() + ";");   // 80 pour rajouter l'opacité
    }

}
