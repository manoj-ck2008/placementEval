package com.agrelius.placementeval.ui.auth;

import com.agrelius.placementeval.auth.AuthService;
import com.agrelius.placementeval.exceptions.AuthenticationException;
import com.agrelius.placementeval.auth.SessionContext;
import com.agrelius.placementeval.exceptions.UnauthorizedRoleException;
import com.agrelius.placementeval.domain.UserProfile;
import com.agrelius.placementeval.ui.components.TactileCopperButton;
import com.agrelius.placementeval.ui.components.ToastBanner;
import com.agrelius.placementeval.ui.nav.GooeyTabStrip;
import com.agrelius.placementeval.ui.shader.AmbientObsidianBackdrop;
import com.agrelius.placementeval.ui.shader.RefractiveGlassPane;
import com.agrelius.placementeval.ui.theme.ConcentricRadius;
import com.agrelius.placementeval.ui.theme.FontRegistry;
import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import com.agrelius.placementeval.ui.theme.VectorIcons;
import java.util.Arrays;
import java.util.Objects;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;

/**
 * Obsidian Copper Atelier sign-in and Candidate registration view with inline validation
 * and 1-click Demo Student / Demo Evaluator presets.
 */
public class LoginRegisterView extends StackPane {

    public interface AuthListener {
        void onAuthenticated(UserProfile user);
    }

    private static final String TAB_SIGN_IN = "signin";
    private static final String TAB_REGISTER = "register";

    private final AuthService authService;
    private final SessionContext sessionContext;
    private final AuthListener onAuthenticated;

    private final AmbientObsidianBackdrop backdrop;
    private final RefractiveGlassPane authCard;
    private final GooeyTabStrip modeTabs;
    private final StackPane formContainer = new StackPane();
    private final ToastBanner toastBanner = new ToastBanner();
    private final Label errorBanner = new Label();

    // Sign-in fields
    private final TextField identifierField = new TextField();
    private final PasswordField loginPasswordField = new PasswordField();

    // Register fields
    private final TextField regEmailField = new TextField();
    private final TextField regRollField = new TextField();
    private final TextField regNameField = new TextField();
    private final TextField regBatchField = new TextField("CSE-2026");
    private final TextField regDeptField = new TextField("CSE");
    private final TextField regCgpaField = new TextField("8.50");
    private final PasswordField regPasswordField = new PasswordField();

    private final VBox signInPane;
    private final VBox registerPane;
    private String lastError = "";

    public LoginRegisterView(
            AuthService authService,
            SessionContext sessionContext,
            AuthListener onAuthenticated
    ) {
        this(null, authService, sessionContext, onAuthenticated);
    }

    public LoginRegisterView(
            AmbientObsidianBackdrop backdrop,
            AuthService authService,
            SessionContext sessionContext,
            AuthListener onAuthenticated
    ) {
        this.backdrop = backdrop != null ? backdrop : new AmbientObsidianBackdrop();
        this.authService = Objects.requireNonNull(authService, "authService must not be null");
        this.sessionContext = Objects.requireNonNull(sessionContext, "sessionContext must not be null");
        this.onAuthenticated = onAuthenticated;

        this.authCard = new RefractiveGlassPane(this.backdrop, ObsidianCopperTokens.RADIUS_SHELL);
        this.modeTabs = new GooeyTabStrip(this.backdrop, Arrays.asList(
                new GooeyTabStrip.TabSpec(TAB_SIGN_IN, "Sign In", VectorIcons.IconId.LOCK),
                new GooeyTabStrip.TabSpec(TAB_REGISTER, "Register", VectorIcons.IconId.USER)
        ));
        this.signInPane = buildSignInForm();
        this.registerPane = buildRegisterForm();

        buildView();
        switchMode(TAB_SIGN_IN);
    }

    private void buildView() {
        getStyleClass().add("obsidian-shell");

        VBox heroPanel = buildHeroPanel();
        HBox.setHgrow(heroPanel, Priority.ALWAYS);

        errorBanner.setWrapText(true);
        errorBanner.setVisible(false);
        errorBanner.setManaged(false);
        errorBanner.setFont(FontRegistry.ui(12.5, FontWeight.SEMI_BOLD));
        errorBanner.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.CRIMSON_ALERT));
        double errRadius = ConcentricRadius.inner(ObsidianCopperTokens.RADIUS_SHELL, 16.0);
        errorBanner.setStyle("-fx-background-color: rgba(255, 93, 115, 0.12);"
                + "-fx-border-color: rgba(255, 93, 115, 0.45);"
                + "-fx-border-radius: " + String.format("%.1fpx", errRadius) + ";"
                + "-fx-background-radius: " + String.format("%.1fpx", errRadius) + ";"
                + "-fx-padding: 10px 12px;");
        errorBanner.setMaxWidth(Double.MAX_VALUE);

        modeTabs.setOnTabSelected(new GooeyTabStrip.TabSelectionListener() {
            @Override
            public void onTabSelected(String tabId) {
                switchMode(tabId);
            }
        });

        formContainer.getChildren().setAll(signInPane);

        VBox cardBody = new VBox(16, modeTabs, errorBanner, formContainer);
        cardBody.setPadding(new Insets(26));
        cardBody.setMaxHeight(Region.USE_PREF_SIZE);
        authCard.setMinWidth(430.0);
        authCard.setPrefWidth(460.0);
        authCard.setMaxWidth(480.0);
        authCard.setMaxHeight(Region.USE_PREF_SIZE);
        authCard.setContent(cardBody);

        HBox centerGrid = new HBox(36, heroPanel, authCard);
        centerGrid.setAlignment(Pos.CENTER);
        centerGrid.setPadding(new Insets(36, 48, 36, 48));
        centerGrid.setMaxWidth(1120.0);
        centerGrid.setMaxHeight(Region.USE_PREF_SIZE);

        StackPane centeredWrapper = new StackPane(centerGrid);
        centeredWrapper.setAlignment(Pos.CENTER);

        ScrollPane scrollPane = new ScrollPane(centeredWrapper);
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(true);

        BorderPane overlay = new BorderPane();
        overlay.setCenter(scrollPane);
        StackPane.setAlignment(toastBanner, Pos.TOP_RIGHT);
        StackPane.setMargin(toastBanner, new Insets(20, 24, 0, 0));

        getChildren().addAll(this.backdrop, overlay, toastBanner);
    }

    private VBox buildHeroPanel() {
        Label kicker = new Label("MERIDIAN PLACEMENT EVAL");
        kicker.setFont(FontRegistry.mono(11.5, FontWeight.BOLD));
        kicker.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.COPPER_PRIMARY));

        Label headline = new Label("Calibrated Readiness for Engineering Placements");
        headline.setFont(FontRegistry.display(34.0, FontWeight.BOLD));
        headline.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));
        headline.setWrapText(true);

        Label subtitle = new Label(
                "Timed 7-format technical and behavioral evaluation paired with verified portfolio proof-of-work and SQL-matched company role cutoffs.");
        subtitle.setFont(FontRegistry.ui(14.0, FontWeight.NORMAL));
        subtitle.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_STONE));
        subtitle.setWrapText(true);

        VBox highlights = new VBox(14,
                featureLine(VectorIcons.IconId.TIMER, "Timed 7-Format Arena", "Weighted rubrics, negative marking, and live Emerald/Amber/Crimson countdown."),
                featureLine(VectorIcons.IconId.PORTFOLIO, "Portfolio Proof-of-Work", "Repository and live demo verification synchronized with your composite PRI."),
                featureLine(VectorIcons.IconId.COMPANIES, "Company Cutoff Matcher", "Eligible Now, Within Reach, and Target Roadmap gaps across 18 engineering roles.")
        );
        highlights.setPadding(new Insets(10, 0, 0, 0));

        VBox hero = new VBox(18, kicker, headline, subtitle, highlights);
        hero.setAlignment(Pos.CENTER_LEFT);
        hero.setMaxWidth(520.0);
        return hero;
    }

    private HBox featureLine(VectorIcons.IconId iconId, String title, String detail) {
        StackPane badge = new StackPane(VectorIcons.icon(iconId, 18.0, ObsidianCopperTokens.COPPER_HIGHLIGHT));
        badge.setMinSize(32, 32);
        badge.setPrefSize(32, 32);
        badge.setMaxSize(32, 32);
        badge.setStyle("-fx-background-color: rgba(217, 138, 78, 0.12); -fx-background-radius: 8px;");

        Label t = new Label(title);
        t.setFont(FontRegistry.ui(13.5, FontWeight.BOLD));
        t.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));

        Label d = new Label(detail);
        d.setFont(FontRegistry.ui(12.5, FontWeight.NORMAL));
        d.setTextFill(ObsidianCopperTokens.color("#B6AEA2"));
        d.setWrapText(true);

        VBox copy = new VBox(2, t, d);
        HBox row = new HBox(12, badge, copy);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private VBox buildSignInForm() {
        identifierField.setPromptText("Email or Roll Number (e.g. CS2026-001)");
        loginPasswordField.setPromptText("Password");
        identifierField.setOnAction(e -> loginPasswordField.requestFocus());
        loginPasswordField.setOnAction(e -> attemptSignIn(identifierField.getText(), loginPasswordField.getText()));

        TactileCopperButton signInBtn = new TactileCopperButton("Sign In to Workspace", VectorIcons.IconId.LOCK);
        signInBtn.setMaxWidth(Double.MAX_VALUE);
        signInBtn.setOnAction(e -> attemptSignIn(identifierField.getText(), loginPasswordField.getText()));

        Label demoCaption = new Label("INSTANT DEMO PRESETS");
        demoCaption.setFont(FontRegistry.mono(10.5, FontWeight.BOLD));
        demoCaption.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_STONE));

        TactileCopperButton demoStudentBtn = new TactileCopperButton(
                "Demo Student", VectorIcons.IconId.USER, TactileCopperButton.Variant.SECONDARY_GLASS);
        demoStudentBtn.setMaxWidth(Double.MAX_VALUE);
        demoStudentBtn.setOnAction(e -> signInDemoCandidate());

        TactileCopperButton demoEvalBtn = new TactileCopperButton(
                "Demo Evaluator", VectorIcons.IconId.ADMIN, TactileCopperButton.Variant.SECONDARY_GLASS);
        demoEvalBtn.setMaxWidth(Double.MAX_VALUE);
        demoEvalBtn.setOnAction(e -> signInDemoEvaluator());

        HBox.setHgrow(demoStudentBtn, Priority.ALWAYS);
        HBox.setHgrow(demoEvalBtn, Priority.ALWAYS);
        HBox demoRow = new HBox(10, demoStudentBtn, demoEvalBtn);

        VBox form = new VBox(12,
                labeledField("Email or Roll Number", identifierField),
                labeledField("Password", loginPasswordField),
                signInBtn,
                demoCaption,
                demoRow
        );
        return form;
    }

    private VBox buildRegisterForm() {
        regEmailField.setPromptText("student@meridian.edu");
        regRollField.setPromptText("CS2026-104");
        regNameField.setPromptText("Full Name");
        regBatchField.setPromptText("CS-2026");
        regDeptField.setPromptText("CSE");
        regCgpaField.setPromptText("8.75");
        regPasswordField.setPromptText("Minimum 6 characters");
        regPasswordField.setOnAction(e -> attemptRegister(
                regEmailField.getText(),
                regRollField.getText(),
                regNameField.getText(),
                regBatchField.getText(),
                regDeptField.getText(),
                regCgpaField.getText(),
                regPasswordField.getText()
        ));

        HBox row1 = new HBox(10, labeledField("Roll Number", regRollField), labeledField("Batch", regBatchField));
        HBox row2 = new HBox(10, labeledField("Department", regDeptField), labeledField("CGPA", regCgpaField));
        HBox.setHgrow(row1.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(row1.getChildren().get(1), Priority.ALWAYS);
        HBox.setHgrow(row2.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(row2.getChildren().get(1), Priority.ALWAYS);

        TactileCopperButton registerBtn = new TactileCopperButton(
                "Create Candidate Account", VectorIcons.IconId.CHECK);
        registerBtn.setMaxWidth(Double.MAX_VALUE);
        registerBtn.setOnAction(e -> attemptRegister(
                regEmailField.getText(),
                regRollField.getText(),
                regNameField.getText(),
                regBatchField.getText(),
                regDeptField.getText(),
                regCgpaField.getText(),
                regPasswordField.getText()
        ));

        return new VBox(10,
                labeledField("Candidate Email", regEmailField),
                labeledField("Full Name", regNameField),
                row1,
                row2,
                labeledField("Password", regPasswordField),
                registerBtn
        );
    }

    private static VBox labeledField(String caption, Node field) {
        Label label = new Label(caption);
        label.setFont(FontRegistry.ui(12.0, FontWeight.SEMI_BOLD));
        label.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_STONE));
        VBox box = new VBox(4, label, field);
        return box;
    }

    public final void switchMode(String tabId) {
        clearError();
        if (TAB_REGISTER.equals(tabId)) {
            formContainer.getChildren().setAll(registerPane);
        } else {
            formContainer.getChildren().setAll(signInPane);
        }
    }

    public boolean attemptSignIn(String identifier, String password) {
        clearError();
        try {
            UserProfile user = authService.signIn(identifier, password);
            completeAuth(user);
            return true;
        } catch (AuthenticationException ex) {
            showError(ex.getMessage());
            return false;
        } catch (UnauthorizedRoleException ex) {
            showError(ex.getMessage());
            return false;
        } catch (RuntimeException ex) {
            showError("Sign-in failed: " + ex.getMessage());
            return false;
        }
    }

    public boolean signInDemoCandidate() {
        clearError();
        try {
            UserProfile user = authService.signInDemoCandidate();
            completeAuth(user);
            return true;
        } catch (RuntimeException ex) {
            showError("Demo student sign-in unavailable: " + ex.getMessage());
            return false;
        }
    }

    public boolean signInDemoEvaluator() {
        clearError();
        try {
            UserProfile user = authService.signInDemoEvaluator();
            completeAuth(user);
            return true;
        } catch (RuntimeException ex) {
            showError("Demo evaluator sign-in unavailable: " + ex.getMessage());
            return false;
        }
    }

    public boolean attemptRegister(
            String email,
            String rollNumber,
            String fullName,
            String batchCode,
            String department,
            String cgpaText,
            String password
    ) {
        clearError();
        double cgpa;
        try {
            cgpa = Double.parseDouble(cgpaText == null ? "" : cgpaText.trim());
        } catch (NumberFormatException ex) {
            showError("CGPA must be a numeric value between 0.00 and 10.00.");
            return false;
        }

        try {
            UserProfile user = authService.registerCandidate(
                    email, rollNumber, fullName, batchCode, department, cgpa, password);
            completeAuth(user);
            return true;
        } catch (AuthenticationException ex) {
            showError(ex.getMessage());
            return false;
        } catch (RuntimeException ex) {
            showError("Registration failed: " + ex.getMessage());
            return false;
        }
    }

    public String lastErrorMessage() {
        return lastError;
    }

    public void setReducedMotion(boolean reducedMotion) {
        backdrop.setReducedMotion(reducedMotion);
        authCard.setReducedMotion(reducedMotion);
        modeTabs.setReducedMotion(reducedMotion);
        toastBanner.setReducedMotion(reducedMotion);
    }

    public void startVisuals() {
        backdrop.start();
        authCard.start();
        modeTabs.start();
    }

    public void dispose() {
        backdrop.stop();
        authCard.dispose();
        modeTabs.dispose();
        toastBanner.dispose();
    }

    private void completeAuth(UserProfile user) {
        sessionContext.startSession(user);
        toastBanner.show(ToastBanner.Tone.SUCCESS_EMERALD, "Signed In", "Welcome, " + user.fullName());
        if (onAuthenticated != null) {
            onAuthenticated.onAuthenticated(user);
        }
    }

    private void showError(String message) {
        this.lastError = message == null ? "Authentication error." : message;
        errorBanner.setText(this.lastError);
        errorBanner.setVisible(true);
        errorBanner.setManaged(true);
    }

    private void clearError() {
        this.lastError = "";
        errorBanner.setText("");
        errorBanner.setVisible(false);
        errorBanner.setManaged(false);
    }
}
