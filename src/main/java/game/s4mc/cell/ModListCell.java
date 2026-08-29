package game.s4mc.cell;

import game.s4mc.App;
import game.s4mc.i18n.I18N;
import game.s4mc.manager.DataManager;
import game.s4mc.model.Mod;
import game.s4mc.service.VersionChecker;
import game.s4mc.ui.FXWindow;
import game.s4mc.utils.NodeUtils;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontPosture;
import javafx.scene.text.FontWeight;
import javafx.stage.StageStyle;
import org.kordamp.ikonli.materialdesign2.*;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Optional;
import java.util.function.Consumer;

public class ModListCell extends ListCell<Mod> {
    private final HBox content;
    private final ImageView imageView = new ImageView();
    private final Label nameLabel = new Label();
    private final Label descriptionLabel = new Label();
    private final Label versionLabel = new Label();
    private final StackPane versionBadge = new StackPane(versionLabel);
    private final Button btnCheck, btnActual, btnEdit, btnFolder, btnBrowser, btnDelete;

    private final Consumer<Mod> onDelete;
    private final Consumer<Mod> onEdit;

    public ModListCell(Consumer<Mod> onDelete, Consumer<Mod> onEdit) {
        setStyle("-fx-padding: 0px;");

        this.onDelete = onDelete;
        this.onEdit = onEdit;

        StackPane imageContainer = createImageContainer();
        VBox textContainer = createTextContainer();
        VBox badgeContainer = createBadgeContainer();

        btnCheck = NodeUtils.createIconButton(MaterialDesignC.CLOUD_REFRESH_VARIANT, I18N.getStringProperty("i18n.check_updates"));
        btnActual = NodeUtils.createIconButton(MaterialDesignC.CHECK_ALL, I18N.getStringProperty("i18n.mark_up_to_date"));
        btnEdit = NodeUtils.createIconButton(MaterialDesignP.PEN, I18N.getStringProperty("i18n.edit"));
        btnFolder = NodeUtils.createIconButton(MaterialDesignF.FOLDER_OPEN, I18N.getStringProperty("i18n.open_folder"));
        btnBrowser = NodeUtils.createIconButton(MaterialDesignW.WEB, I18N.getStringProperty("i18n.open_in_browser"));
        btnDelete = NodeUtils.createIconButton(MaterialDesignD.DELETE, I18N.getStringProperty("i18n.delete"));

        HBox buttonsBox = new HBox(5, btnCheck, btnActual, btnEdit, btnFolder, btnBrowser, btnDelete);
        buttonsBox.setAlignment(Pos.CENTER_RIGHT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        content = new HBox(15, imageContainer, textContainer, spacer, badgeContainer, buttonsBox);
        content.setPadding(new Insets(10));
        content.setAlignment(Pos.CENTER_LEFT);

        setupActions();
    }

    private StackPane createImageContainer() {
        imageView.setFitWidth(150);
        imageView.setFitHeight(imageView.getFitWidth() * 9 / 16);
        imageView.setPreserveRatio(false);

        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(imageView.fitWidthProperty());
        clip.heightProperty().bind(imageView.fitHeightProperty());
        clip.setArcWidth(16);
        clip.setArcHeight(16);
        imageView.setClip(clip);

        StackPane imageContainer = new StackPane(imageView);
        imageContainer.prefWidthProperty().bind(imageView.fitWidthProperty());
        imageContainer.prefHeightProperty().bind(imageView.fitHeightProperty());
        imageContainer.minWidthProperty().bind(imageView.fitWidthProperty());
        imageContainer.minHeightProperty().bind(imageView.fitHeightProperty());

        imageContainer.setStyle("-fx-background-color: transparent;");

        return imageContainer;
    }

    private VBox createTextContainer() {
        nameLabel.setFont(Font.font("System", FontWeight.BOLD, 18));

        descriptionLabel.setFont(Font.font("System", FontPosture.ITALIC, 14));
        descriptionLabel.setTextFill(Color.GRAY);
        descriptionLabel.setWrapText(true);
        descriptionLabel.setMaxWidth(400);

        VBox textContainer = new VBox(4, nameLabel, descriptionLabel);
        textContainer.setAlignment(Pos.CENTER_LEFT);

        return textContainer;
    }

    private VBox createBadgeContainer() {
        versionLabel.setTextFill(Color.WHITE);
        versionLabel.setFont(Font.font("System", FontWeight.BOLD, 12));

        versionBadge.setPadding(new Insets(3, 8, 3, 8));
        versionBadge.setMaxHeight(Region.USE_PREF_SIZE);
        versionBadge.setAlignment(Pos.CENTER);

        VBox badgeContainer = new VBox(versionBadge);
        badgeContainer.setAlignment(Pos.CENTER);
        badgeContainer.setMinWidth(60);

        return badgeContainer;
    }

    private void setupActions() {
        btnEdit.setOnAction(_ -> {
            if (getItem() != null) {
                onEdit.accept(getItem());
            }
        });

        btnDelete.setOnAction(_ -> {
            if (getItem() != null) {
                Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
                alert.initStyle(StageStyle.UNIFIED);
                alert.titleProperty().bind(I18N.getStringProperty("i18n.deleting"));
                alert.setHeaderText(null);
                alert.contentTextProperty().bind(I18N.getStringProperty("i18n.deleting_info").map(value -> String.format(value, getItem().getName())));
                alert.setOnShowing(_ -> {
                    Scene scene = alert.getDialogPane().getScene();
                    if (scene != null) {
                        scene.setFill(Color.rgb(0, 0, 0, 0.01));
                        scene.getWindow().setOpacity(1.0);
                    }
                });

                FXWindow.addStageIcon(alert);
                FXWindow.applyWindowTheme(alert);
                FXWindow.installStyle(alert.getDialogPane().getScene());

                if (getScene() != null) {
                    alert.initOwner(getScene().getWindow());
                }

                alert.showAndWait().ifPresent(response -> {
                    if (response == ButtonType.OK) {
                        onDelete.accept(getItem());
                    }
                });
            }
        });

        btnFolder.setOnAction(_ -> {
            Optional.ofNullable(getItem())
                    .map(Mod::getLocalPath)
                    .map(File::new)
                    .map(File::toURI)
                    .ifPresent(App::openURI);
        });

        btnBrowser.setOnAction(_ -> {
            Optional.ofNullable(getItem())
                    .map(Mod::getModUrl)
                    .map(url -> {
                        try {
                            return new URI(url);
                        } catch (URISyntaxException e) {
                            e.printStackTrace();
                        }
                        return null;
                    })
                    .ifPresent(App::openURI);
        });

        btnActual.setOnAction(_ -> {
            Mod mod = getItem();
            if (mod != null && mod.getNewVersion() != null && !mod.getNewVersion().isEmpty()) {
                mod.setUpToDate(true);
                mod.setVersion(mod.getNewVersion());
                mod.setNewVersion(null);
                updateItem(mod, false);
                DataManager.getInstance().save();
            }
        });

        btnCheck.setOnAction(e -> {
            Mod mod = getItem();
            if (mod == null || mod.getModUrl() == null || mod.getVersionRuleUUID() == null) {
                return;
            }

            btnCheck.setDisable(true);
            VersionChecker.checkVersion(mod.getModUrl(), mod.getVersionRuleUUID())
                    .thenAccept(remoteVersion -> {
                        Platform.runLater(() -> {
                            btnCheck.setDisable(false);

                            if (remoteVersion == null) {
                                versionBadge.setStyle("-fx-background-color: #f39c12; -fx-background-radius: 20;");
                            } else {
                                boolean match = VersionChecker.versionsMatch(mod.getVersion(), remoteVersion);
                                mod.setUpToDate(match);
                                if (!match) {
                                    mod.setNewVersion(remoteVersion);
                                }

                                updateItem(mod, false);
                                DataManager.getInstance().save();
                            }
                        });
                    });
        });
    }

    @Override
    protected void updateItem(Mod mod, boolean empty) {
        super.updateItem(mod, empty);

        if (empty || mod == null) {
            setGraphic(null);
        } else {
            nameLabel.setText(mod.getName());
            descriptionLabel.setText(mod.getDescription());

            String modVersion = mod.getVersion() != null && !mod.getVersion().isEmpty() ? mod.getVersion() : "???";
            versionLabel.setText(
                    mod.isUpToDate()
                            ? modVersion
                            : String.format("%s -> %s", modVersion, mod.getNewVersion())
            );

            String color = "#0c7862";
            if (!mod.isUpToDate()) {
                color = "#c0392b";
            } else if (mod.getVersion() == null || mod.getVersion().isEmpty()) {
                color = "#f39c12";
            }

            versionBadge.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 20;");

            if (mod.getImagePath() != null) {
                try (FileInputStream fis = new FileInputStream(mod.getImagePath())) {
                    imageView.setImage(new Image(fis));
                } catch (IOException e) {
                    imageView.setImage(null);
                }
            } else {
                imageView.setImage(null);
            }

            setGraphic(content);
        }
    }
}