package org.jabref.gui.preferences.ai;

import java.util.Optional;

import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.stage.Window;

import org.jabref.gui.icon.IconTheme;
import org.jabref.gui.preferences.forms.PasswordFieldEditor;
import org.jabref.gui.util.BaseDialog;
import org.jabref.gui.util.BindingsHelper;
import org.jabref.gui.util.IconValidationDecorator;
import org.jabref.gui.util.ViewModelListCellFactory;
import org.jabref.logic.ai.AiNamingUtils;
import org.jabref.logic.ai.models.AiModelService;
import org.jabref.logic.l10n.Localization;
import org.jabref.logic.util.TaskExecutor;
import org.jabref.model.ai.llm.LlmProviderType;

import com.airhacks.afterburner.views.ViewLoader;
import com.dlsc.gemsfx.EnhancedPasswordField;
import de.saxsys.mvvmfx.utils.validation.visualization.ControlsFxVisualizer;

// [impl->req~ai.profiles.providers~1]
// [impl->req~ai.llms.test-connection~1]
public class EditLlmProviderDialog extends BaseDialog<Boolean> {
    @FXML private TextField labelField;
    @FXML private ComboBox<LlmProviderType> typeCombo;
    @FXML private TextField apiBaseUrlField;
    @FXML private Button resetUrlButton;
    @FXML private HBox apiKeyContainer;
    @FXML private Button testButton;
    @FXML private ProgressIndicator spinner;
    @FXML private TextArea detailsArea;

    private EnhancedPasswordField apiKeyField;

    private final EditLlmProviderViewModel viewModel;
    private final ControlsFxVisualizer visualizer = new ControlsFxVisualizer();

    public EditLlmProviderDialog(
            LlmProviderItemViewModel item,
            String title,
            ObservableList<LlmProviderItemViewModel> existingProviders,
            AiModelService aiModelService,
            TaskExecutor taskExecutor
    ) {
        setTitle(title);
        this.viewModel = new EditLlmProviderViewModel(item, existingProviders, aiModelService, taskExecutor);

        ViewLoader.view(this)
                  .load()
                  .setAsDialogPane(this);

        Button okButton = (Button) getDialogPane().lookupButton(ButtonType.OK);
        okButton.disableProperty().bind(viewModel.validationStatus().validProperty().not());

        setResultConverter(button -> {
            if (button == ButtonType.OK) {
                viewModel.storeSettings();
                return true;
            }
            return false;
        });
    }

    @FXML
    private void initialize() {
        labelField.textProperty().bindBidirectional(viewModel.labelProperty());

        typeCombo.setItems(viewModel.availableTypesProperty());
        typeCombo.valueProperty().bindBidirectional(viewModel.typeProperty());
        new ViewModelListCellFactory<LlmProviderType>()
                .withText(AiNamingUtils::getDisplayName)
                .install(typeCombo);

        apiBaseUrlField.textProperty().bindBidirectional(viewModel.apiBaseUrlProperty());
        apiBaseUrlField.disableProperty().bind(viewModel.disableApiBaseUrlProperty());

        resetUrlButton.disableProperty().bind(viewModel.disableApiBaseUrlProperty());
        resetUrlButton.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        resetUrlButton.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        resetUrlButton.prefHeightProperty().bind(apiBaseUrlField.heightProperty());
        resetUrlButton.prefWidthProperty().bind(apiBaseUrlField.heightProperty());

        apiKeyField = PasswordFieldEditor.create(viewModel.apiKeyProperty())
                                         .withRevealButton()
                                         .withClearButton()
                                         .field();
        HBox.setHgrow(apiKeyField, Priority.ALWAYS);
        apiKeyField.disableProperty().bind(viewModel.disableApiKeyProperty());
        apiKeyContainer.getChildren().setAll(apiKeyField);

        testButton.disableProperty().bind(viewModel.disableConnectionTestProperty());
        bindTestConnectionButton(testButton, viewModel.connectionTestStateProperty());

        spinner.visibleProperty().bind(viewModel.connectionTestStateProperty().isEqualTo(ConnectionTestState.TESTING));
        spinner.managedProperty().bind(spinner.visibleProperty());

        detailsArea.textProperty().bind(viewModel.connectionTestDetailsProperty());
        detailsArea.visibleProperty().bind(viewModel.connectionTestDetailsProperty().isNotEmpty());
        detailsArea.managedProperty().bind(detailsArea.visibleProperty());
        detailsArea.visibleProperty().addListener((_, _, _) -> resizeToScene(this));

        Platform.runLater(() -> {
            visualizer.setDecoration(new IconValidationDecorator());
            visualizer.initVisualization(viewModel.labelValidation(), labelField);
            visualizer.initVisualization(viewModel.apiBaseUrlValidation(), apiBaseUrlField);
            visualizer.initVisualization(viewModel.apiKeyValidation(), apiKeyField);
            labelField.requestFocus();
        });
    }

    static void bindTestConnectionButton(Button button, ReadOnlyObjectProperty<ConnectionTestState> state) {
        button.textProperty().bind(state.map(value -> switch (value) {
            case IDLE ->
                    Localization.lang("Test connection");
            case TESTING ->
                    Localization.lang("Testing...");
            case SUCCESS ->
                    Localization.lang("Connection successful");
            case FAILED ->
                    Localization.lang("Connection failed");
        }));
        button.graphicProperty().bind(state.map(value -> switch (value) {
            case IDLE ->
                    null;
            case TESTING ->
                    IconTheme.JabRefIcons.REFRESH.getGraphicNode();
            case SUCCESS ->
                    IconTheme.JabRefIcons.SUCCESS.getGraphicNode();
            case FAILED ->
                    IconTheme.JabRefIcons.ERROR.getGraphicNode();
        }));
        BindingsHelper.listen(state, value -> {
            button.getStyleClass().removeAll("text-success", "text-danger");
            switch (value) {
                case SUCCESS ->
                        button.getStyleClass().add("text-success");
                case FAILED ->
                        button.getStyleClass().add("text-danger");
                default -> {
                }
            }
        });
    }

    static void resizeToScene(BaseDialog<?> dialog) {
        Platform.runLater(() -> Optional.ofNullable(dialog.getDialogPane().getScene())
                                        .map(Scene::getWindow)
                                        .ifPresent(Window::sizeToScene));
    }

    @FXML
    private void resetApiBaseUrl() {
        viewModel.resetApiBaseUrl();
    }

    @FXML
    private void testConnection() {
        viewModel.testConnection();
    }
}
