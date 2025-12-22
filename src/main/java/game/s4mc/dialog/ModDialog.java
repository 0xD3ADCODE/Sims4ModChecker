package game.s4mc.dialog;

import game.s4mc.i18n.I18N;
import game.s4mc.manager.DataManager;
import game.s4mc.model.Mod;
import game.s4mc.service.VersionChecker;
import game.s4mc.service.model.ScanResult;
import game.s4mc.ui.FXWindow;
import javafx.application.Platform;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.ImagePattern;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.TextAlignment;
import javafx.stage.DirectoryChooser;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.nio.file.Files;
import java.util.List;
import java.util.function.BiConsumer;

public class ModDialog {
    private final Dialog<Mod> dialog;
    private final Mod modToEdit;
    private final BiConsumer<Boolean, Mod> onResult;
    private final boolean isEditing;

    private GridPane grid;
    private StackPane dropZone;
    private Rectangle previewRect;
    private Label dropLabel;

    private TextField pathField;
    private TextField nameField;
    private TextArea descriptionField;
    private TextField linkField;

    private Button btnCheckVersion;
    private ComboBox<ScanResult> versionSelector;

    private ButtonType saveButton;

    private final List<Node> dependentNodes;

    private final String[] savedImagePathRef = {null};

    public static void showModDialog(Stage owner, Mod modToEdit, BiConsumer<Boolean, Mod> onResult) {
        new ModDialog(owner, modToEdit, onResult).show();
    }

    private ModDialog(Stage owner, Mod modToEdit, BiConsumer<Boolean, Mod> onResult) {
        this.modToEdit = modToEdit;
        this.onResult = onResult;
        this.isEditing = modToEdit != null;

        dialog = new Dialog<>();
        dialog.initStyle(StageStyle.UNIFIED);
        dialog.titleProperty().bind(I18N.getStringProperty(isEditing ? "i18n.edit_mod" : "i18n.add_mod"));
        dialog.setResizable(true);
        dialog.setHeaderText(null);
        dialog.initOwner(owner);

        FXWindow.addStageIcon(dialog);
        FXWindow.applyWindowTheme(dialog);
        FXWindow.installStyle(dialog.getDialogPane().getScene());

        dialog.setOnShowing(_ -> {
            Scene scene = dialog.getDialogPane().getScene();
            if (scene != null) {
                scene.setFill(Color.rgb(0, 0, 0, 0.01));
                scene.getWindow().setOpacity(1.0);
            }
        });

        addButtons();

        createGrid();
        createImageDropZone();
        createFolderPathZone();
        createNameZone();
        createDescriptionZone();
        createLinkZone();
        createCheckVersionZone();

        dependentNodes = List.of(
                dropZone, nameField, descriptionField, linkField,
                btnCheckVersion, versionSelector,
                dialog.getDialogPane().lookupButton(saveButton)
        );

        dialog.getDialogPane().setContent(grid);
    }

    private void addButtons() {
        ButtonType cancelButton = new ButtonType(
                I18N.getStringProperty("i18n.cancel").get(),
                ButtonBar.ButtonData.CANCEL_CLOSE
        );
        saveButton = new ButtonType(
                I18N.getStringProperty(isEditing ? "i18n.save" : "i18n.add").get(),
                ButtonBar.ButtonData.OK_DONE
        );
        dialog.getDialogPane().getButtonTypes().addAll(cancelButton, saveButton);
    }

    private void createGrid() {
        grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 20, 10, 20));

        ColumnConstraints col1 = new ColumnConstraints();
        col1.setMinWidth(Region.USE_PREF_SIZE);
        col1.setHgrow(Priority.NEVER);
        col1.setHalignment(HPos.RIGHT);

        ColumnConstraints col2 = new ColumnConstraints();
        col2.setHgrow(Priority.ALWAYS);

        grid.getColumnConstraints().addAll(col1, col2);
    }

    private void createImageDropZone() {
        double zoneWidth = 240;
        double zoneHeight = 135;
        dropZone = new StackPane();
        dropZone.setPrefSize(zoneWidth, zoneHeight);
        dropZone.setMaxSize(zoneWidth, zoneHeight);
        dropZone.getStyleClass().add("cover-drag-n-drop");

        dropLabel = new Label();
        dropLabel.setText(I18N.getStringProperty("i18n.drag_n_drop_cover").get());
        dropLabel.setTextAlignment(TextAlignment.CENTER);
        previewRect = new Rectangle(zoneWidth, zoneHeight);
        previewRect.setVisible(false);

        dropZone.getChildren().addAll(previewRect, dropLabel);

        setupDragAndDrop();

        grid.add(createGridLabel("i18n.cover"), 0, 1);
        grid.add(dropZone, 1, 1);
    }

    private void createFolderPathZone() {
        pathField = new TextField();
        pathField.promptTextProperty().bind(I18N.getStringProperty("i18n.mod_folder"));
        HBox.setHgrow(pathField, Priority.ALWAYS);

        pathField.textProperty().addListener(
                (_, oldVal, newVal) -> {
                    File dir = new File(newVal);
                    boolean isDir = dir.exists() && dir.isDirectory();

                    for (Node node : dependentNodes) {
                        if (node != dialog.getDialogPane().lookupButton(saveButton)) {
                            node.setDisable(!isDir);
                        }
                    }

                    if (isDir && !isEditing && (oldVal == null || oldVal.isEmpty())) {
                        if (nameField.getText().isEmpty()) {
                            nameField.setText(dir.getName());
                        }

                        File[] images = dir.listFiles((d, name) -> name.toLowerCase().matches(".*\\.(png|jpg|jpeg|webp)"));
                        if (images != null && images.length > 0) {
                            File imageFile = images[0];
                            try {
                                Image image = new Image(new FileInputStream(imageFile));
                                previewRect.setFill(new ImagePattern(image));
                                previewRect.setVisible(true);
                                dropLabel.setVisible(false);
                                savedImagePathRef[0] = imageFile.getAbsolutePath();
                            } catch (FileNotFoundException e) {
                                e.printStackTrace();
                            }
                        }

                        File[] urlFiles = dir.listFiles((d, name) -> name.toLowerCase().endsWith(".url"));
                        if (urlFiles != null && urlFiles.length > 0) {
                            String extractedUrl = parseUrlFile(urlFiles[0]);
                            if (extractedUrl != null) {
                                linkField.setText(extractedUrl);
                            }
                        }
                    }

                    boolean nameValid = !nameField.getText().trim().isEmpty();
                    dialog.getDialogPane().lookupButton(saveButton).setDisable(!isDir || !nameValid);
                }
        );

        Button btnChoosePath = new Button("...");
        btnChoosePath.setOnAction(_ -> {
            DirectoryChooser dc = new DirectoryChooser();
            if (isEditing) {
                File current = new File(pathField.getText());
                if (current.exists()) dc.setInitialDirectory(current);
            }
            File f = dc.showDialog(dialog.getOwner());
            if (f != null) pathField.setText(f.getAbsolutePath());
        });

        grid.add(createGridLabel("i18n.folder"), 0, 0);
        grid.add(new HBox(5, pathField, btnChoosePath), 1, 0);
    }

    private void createNameZone() {
        nameField = new TextField();
        nameField.promptTextProperty().bind(I18N.getStringProperty("i18n.name"));

        nameField.textProperty().addListener((_, _, v) -> {
            File dir = new File(pathField.getText());
            boolean isDir = dir.exists() && dir.isDirectory();
            dialog.getDialogPane().lookupButton(saveButton).setDisable(!isDir || v.trim().isEmpty());
        });

        grid.add(createGridLabel("i18n.name"), 0, 2);
        grid.add(nameField, 1, 2);
    }

    private void createDescriptionZone() {
        descriptionField = new TextArea();
        descriptionField.promptTextProperty().bind(I18N.getStringProperty("i18n.description"));
        descriptionField.setPrefRowCount(3);

        grid.add(createGridLabel("i18n.description"), 0, 3);
        grid.add(descriptionField, 1, 3);
    }

    private void createLinkZone() {
        linkField = new TextField();
        linkField.promptTextProperty().bind(I18N.getStringProperty("i18n.site_url"));

        linkField.textProperty().addListener((_, _, newVal) -> {
            boolean hasLink = newVal != null && !newVal.trim().isEmpty();
            if (!dependentNodes.contains(linkField)) {
                btnCheckVersion.setDisable(!hasLink);
            }
        });

        grid.add(createGridLabel("i18n.url"), 0, 4);
        grid.add(linkField, 1, 4);
    }

    private void createCheckVersionZone() {
        btnCheckVersion = new Button(I18N.getStringProperty("i18n.obtain_version").get());
        btnCheckVersion.setMinWidth(Region.USE_PREF_SIZE);
        btnCheckVersion.setDisable(true);

        btnCheckVersion.setOnAction(e -> {
            String url = linkField.getText();
            if (url == null || url.isEmpty()) return;

            btnCheckVersion.setDisable(true);
            btnCheckVersion.setText(I18N.getStringProperty("i18n.searching").get());

            VersionChecker.scanForVersions(url).thenAccept(results -> {
                Platform.runLater(() -> {
                    btnCheckVersion.setDisable(false);
                    btnCheckVersion.setText(I18N.getStringProperty("i18n.obtain_version").get());

                    versionSelector.getItems().clear();
                    versionSelector.setDisable(false);

                    if (results.isEmpty()) {
                        versionSelector.setPromptText(I18N.getStringProperty("i18n.versions_not_found").get());
                    } else {
                        versionSelector.getItems().addAll(results);
                        versionSelector.getSelectionModel().selectFirst();
                    }
                });
            });
        });

        versionSelector = new ComboBox<>();
        versionSelector.setPromptText(I18N.getStringProperty("i18n.check_version_first").get());
        versionSelector.setDisable(true);
        versionSelector.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(versionSelector, Priority.ALWAYS);

        grid.add(createGridLabel("i18n.version"), 0, 5);
        grid.add(new HBox(5, btnCheckVersion, versionSelector), 1, 5);
    }

    private void show() {
        if (isEditing) {
            pathField.setText(modToEdit.getLocalPath());
            nameField.setText(modToEdit.getName());
            descriptionField.setText(modToEdit.getDescription());
            linkField.setText(modToEdit.getModUrl());

            savedImagePathRef[0] = modToEdit.getImagePath();
            if (modToEdit.getImagePath() != null) {
                try {
                    Image img = new Image(new FileInputStream(modToEdit.getImagePath()));
                    previewRect.setFill(new ImagePattern(img));
                    previewRect.setVisible(true);
                    dropLabel.setVisible(false);
                } catch (Exception ignored) {
                }
            }

            ScanResult current = new ScanResult(
                    modToEdit.getVersionRuleUUID(),
                    I18N.getStringProperty("i18n.current_rule").get(),
                    "ID: " + modToEdit.getVersionRuleUUID(),
                    modToEdit.getVersion()
            );
            versionSelector.getItems().add(current);
            versionSelector.setValue(current);

            dialog.getDialogPane().lookupButton(saveButton).setDisable(false);
            btnCheckVersion.setDisable(linkField.getText().isEmpty());
        } else {
            dependentNodes.forEach(node -> node.setDisable(true));
        }

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveButton) {
                String coverPath = savedImagePathRef[0];
                if (coverPath != null && coverPath.startsWith("URL:")) {
                    coverPath = DataManager.getInstance().downloadAndSaveImage(coverPath.substring(4));
                } else if (coverPath != null && new File(coverPath).exists() && !coverPath.contains(File.separator + "covers" + File.separator)) {
                    coverPath = DataManager.getInstance().saveImage(new File(coverPath));
                }

                String versionString = "Unknown";
                String ruleUUID = null;

                if (versionSelector.getValue() != null) {
                    versionString = versionSelector.getValue().versionFound();
                    ruleUUID = versionSelector.getValue().ruleUUID();
                } else if (isEditing) {
                    versionString = modToEdit.getVersion();
                    ruleUUID = modToEdit.getVersionRuleUUID();
                }

                if (isEditing) {
                    modToEdit.setName(nameField.getText());
                    modToEdit.setDescription(descriptionField.getText());
                    modToEdit.setModUrl(linkField.getText());
                    modToEdit.setLocalPath(pathField.getText());
                    modToEdit.setVersion(versionString);
                    modToEdit.setVersionRuleUUID(ruleUUID);
                    modToEdit.setImagePath(coverPath);
                    return modToEdit;
                } else {
                    return new Mod(nameField.getText(), descriptionField.getText(), linkField.getText(), pathField.getText(), versionString, coverPath, ruleUUID);
                }
            }
            return null;
        });

        dialog.showAndWait().ifPresent(resultMod -> onResult.accept(isEditing, resultMod));
    }

    private static String parseUrlFile(File file) {
        try {
            List<String> lines = Files.readAllLines(file.toPath());
            for (String line : lines) {
                if (line.toLowerCase().startsWith("url=")) {
                    return line.substring(4).trim();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    private void setupDragAndDrop() {
        dropZone.setOnDragOver(event -> {
            if (event.getGestureSource() != dropZone &&
                    (event.getDragboard().hasFiles() || event.getDragboard().hasUrl() || event.getDragboard().hasString())) {
                event.acceptTransferModes(TransferMode.COPY_OR_MOVE);
            }
            event.consume();
        });

        dropZone.setOnDragDropped(event -> {
            Dragboard db = event.getDragboard();
            boolean success = false;
            String imageUrl = null;

            if (db.hasFiles()) {
                File file = db.getFiles().getFirst();
                if (file.getName().toLowerCase().matches(".*\\.(png|jpg|jpeg|gif|webp)")) {
                    try {
                        imageUrl = file.toURI().toString();
                        savedImagePathRef[0] = file.getAbsolutePath();
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
            } else if (db.hasUrl() || db.hasString()) {
                String url = db.hasUrl() ? db.getUrl() : db.getString();
                if (url != null && (url.startsWith("http") || url.startsWith("https"))) {
                    imageUrl = url;
                    savedImagePathRef[0] = "URL:" + url;
                }
            }

            if (imageUrl != null) {
                Image image = new Image(imageUrl, true);

                Runnable applyImage = () -> {
                    if (!image.isError()) {
                        previewRect.setFill(new ImagePattern(image));
                        previewRect.setVisible(true);
                        dropLabel.setVisible(false);
                    } else {
                        dropLabel.setText(I18N.getStringProperty("i18n.loading_error").get());
                        dropLabel.setVisible(true);
                    }
                };

                if (image.getProgress() == 1.0) {
                    applyImage.run();
                } else {
                    dropLabel.setVisible(true);
                    dropLabel.setText(I18N.getStringProperty("i18n.loading").get());

                    image.progressProperty().addListener((_, _, newValue) -> {
                        if (newValue.doubleValue() == 1.0) {
                            Platform.runLater(applyImage);
                        }
                    });

                    image.errorProperty().addListener((_, _, newValue) -> {
                        if (newValue) {
                            Platform.runLater(() -> dropLabel.setText(I18N.getStringProperty("i18n.error").get()));
                        }
                    });
                }
                success = true;
            }

            event.setDropCompleted(success);
            event.consume();
        });
    }

    private Label createGridLabel(String stringId) {
        Label label = new Label();
        label.textProperty().bind(I18N.getStringProperty(stringId).map(string -> string + ":"));
        return label;
    }
}
