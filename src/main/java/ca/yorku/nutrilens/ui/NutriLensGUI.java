package ca.yorku.nutrilens.ui;

import java.io.File;

import ca.yorku.nutrilens.app.AppFactory;
import ca.yorku.nutrilens.controller.ProductAnalysisController;
import ca.yorku.nutrilens.model.ComparisonResult;
import ca.yorku.nutrilens.model.LabelScanResult;
import ca.yorku.nutrilens.model.NutritionFacts;
import ca.yorku.nutrilens.model.Micronutrients;
import ca.yorku.nutrilens.model.ParsedNutritionLabel;
import ca.yorku.nutrilens.model.Product;
import ca.yorku.nutrilens.model.ProductAnalysis;
import ca.yorku.nutrilens.service.NutritionDashboardMetrics;
import ca.yorku.nutrilens.service.ProductDataQualityService;
import ca.yorku.nutrilens.service.HtmlAnalysisReportService;
import ca.yorku.nutrilens.service.ServiceDiagnostics;
import ca.yorku.nutrilens.model.ResearchCitation;
import ca.yorku.nutrilens.model.IngredientRiskReport;
import ca.yorku.nutrilens.model.IngredientEvidenceBrief;
import java.util.List;
import ca.yorku.nutrilens.model.ServingBasis;
import ca.yorku.nutrilens.model.ServingUnit;
import ca.yorku.nutrilens.model.FoodCategory;
import ca.yorku.nutrilens.repository.SavedAnalysis;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.Node;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.paint.Color;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Tooltip;
import java.util.prefs.Preferences;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.Modality;

/**
 * First working GUI slice: manual entry, score breakdown, ingredients, serving
 * math.
 */
public final class NutriLensGUI extends Application {

    private final ProductAnalysisController controller = AppFactory.createController();
    private final TextField name = new TextField("Sample product");
    private final TextField serving = new TextField("40");

    private record BarcodeLookupResult(
            String barcode,
            ProductAnalysis analysis
            ) {}

    private final ComboBox<ServingUnit> servingUnit
            = new ComboBox<>();

    private final TextField calories = new TextField("150");
    private final TextField protein = new TextField("5");
    private final TextField carbs = new TextField("22");
    private final TextField fat = new TextField("5");
    private final TextField fibre = new TextField("4");
    private final TextField totalSugar = new TextField("");
    private final TextField addedSugar = new TextField("3");
    private final TextField saturatedFat = new TextField("1");
    private final TextField sodium = new TextField("125");
    private final TextField microDv = new TextField("");
    // Named micronutrient amounts per label serving (null/blank = unreported).
    private final TextField vitaminC = new TextField("");
    private final TextField vitaminD = new TextField("");
    private final TextField calcium = new TextField("");
    private final TextField iron = new TextField("");
    private final TextField potassium = new TextField("");
    private final TextField magnesium = new TextField("");
    private final TextField vitaminB12 = new TextField("");
    private FlowPane micronutrientAtlas;
    private Label micronutrientCoverage;

    private final TextArea ingredients = new TextArea("Oats, almonds, dried fruit");
    private final TextField requested = new TextField("100");
    private final TextArea output = new TextArea();
    private ProductAnalysis last;

    // UI-only state; calculations and evidence remain owned by the controller.
    private Label summaryName;
    private Label summaryScore;
    private Label summaryStatus;
    private Label qualityStatus;
    private Label qualityHint;
    private final ProductDataQualityService qualityService = new ProductDataQualityService();
    private boolean populatingForm;
    private Canvas scoreCanvas;
    private Label scoreContextNote;
    private Label scoreFactorText;
    private final ComboBox<FoodCategory> foodCategory = new ComboBox<>();
    private Label completenessValue;
    private Label proteinDisplay;
    private Label carbsDisplay;
    private Label fatDisplay;
    private ProgressBar proteinProgress;
    private ProgressBar carbsProgress;
    private ProgressBar fatProgress;
    private final Preferences uiPreferences = Preferences.userNodeForPackage(NutriLensGUI.class);
    private Label knownMetric;
    private Label savedMetric;
    private Stage chatStage;
    private ProductAnalysis chatAnalysis;


    @Override
    public void start(Stage stage) {
        servingUnit.getItems().setAll(ServingUnit.GRAMS, ServingUnit.MILLILITRES);
        servingUnit.setValue(ServingUnit.GRAMS);
        foodCategory.getItems().setAll(FoodCategory.values());
        foodCategory.setValue(FoodCategory.UNSPECIFIED);
        foodCategory.setMaxWidth(Double.MAX_VALUE);
        foodCategory.setTooltip(new Tooltip(
                "Optional. Choose the food type based on the actual product, not its sugar or calorie value."));

        servingUnit.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(ServingUnit unit) {
                return unit == null ? "Unit" : unit.symbol();
            }
            @Override public ServingUnit fromString(String text) {
                return "mL".equalsIgnoreCase(text) ? ServingUnit.MILLILITRES : ServingUnit.GRAMS;
            }
        });
        name.setPromptText("e.g., Whole-grain cereal");
        ingredients.setPromptText("Ingredients, separated by commas");
        ingredients.setWrapText(true);
        ingredients.setPrefRowCount(3);
        output.setEditable(false);
        output.setWrapText(true);
        output.setPrefRowCount(18);
        output.getStyleClass().add("report-output");
        output.setText("Welcome to NutriLens AI.\n\n"
                + "1. Enter label values or import a label/barcode.\n"
                + "2. Review and correct the information.\n"
                + "3. Analyze and explore the evidence.\n\n"
                + "Scores are prototype nutritional heuristics, not medical advice.");

        Button analyze = actionButton("Analyze manual label", "primary-button", () -> analyze());
        Button save = actionButton("Save Analysis", "accent-button", () -> saveAnalysis());
        Button history = actionButton("View History", "tool-button", () -> showHistory());
        Button compare = actionButton("Compare Saved Products", "tool-button", () -> compareSavedProducts());
        Button upload = new Button("Upload Food Label");
        upload.getStyleClass().add("tool-button");
        upload.setOnAction(event -> uploadFoodLabel(stage, upload));
        Button barcode = new Button("Scan Barcode Image");
        barcode.getStyleClass().add("tool-button");
        barcode.setOnAction(event -> scanBarcodeImage(stage, barcode));
        Button explain = new Button("Explain Ingredient (AI)");
        explain.getStyleClass().add("tool-button");
        explain.setOnAction(event -> explainIngredientWithAI(explain));
        Button ask = new Button("Ask About Product (AI)");
        ask.getStyleClass().add("tool-button");
        ask.setOnAction(event -> askAboutProductWithAI(ask));
        Button chat = new Button("Product Chat · Follow-ups");
        chat.getStyleClass().add("chat-action-button");
        chat.setTooltip(new Tooltip("Chat about the current product with memory of previous questions"));
        chat.setOnAction(event -> openProductChat(stage));
        Button research = new Button("Find Research (PubMed)");
        research.getStyleClass().add("tool-button");
        research.setOnAction(event -> findResearch(research));
        Button risk = new Button("Assess Ingredient Risk");
        risk.getStyleClass().add("tool-button");
        risk.setOnAction(event -> assessIngredientRisk(risk));
        Button integrated = new Button("Integrated Research + Risk + AI");
        integrated.getStyleClass().add("accent-button");
        integrated.setOnAction(event -> investigateIngredient(integrated));
        Button alternatives = actionButton("Saved Alternatives", "tool-button", () -> showSavedAlternatives());
        Button screening = actionButton("Screen Product Ingredients", "tool-button", () -> screenProductIngredients());
        Button calculate = actionButton("Calculate serving", "secondary-button", () -> calculate());
        Button export = actionButton("Export visible report (.txt)", "tool-button", () -> exportVisibleReport(stage));
        Button exportHtml = actionButton("Export designed report (.html)", "report-download-button", () -> exportHtmlReport(stage));
        exportHtml.setTooltip(new Tooltip("Save a beautiful, self-contained HTML report; print to PDF in your browser"));
        Button audit = actionButton("Review label quality", "quality-check-button", this::reviewDraftQuality);
        audit.setTooltip(new Tooltip("Check for missing or inconsistent nutrients before analyzing"));
        Button diagnostics = actionButton("System status", "theme-button", this::showSystemDiagnostics);
        diagnostics.setTooltip(new Tooltip("Check local OCR and AI configuration without exposing secrets"));

        // Aurora dashboard: a strongly differentiated shell, but the same
        // functional JavaFX controls and controller-backed actions.
        VBox editCard = new VBox(18);
        editCard.getStyleClass().addAll("surface-card", "input-card");
        serving.setMaxWidth(Double.MAX_VALUE);
        servingUnit.setPrefWidth(86);
        HBox servingInputs = new HBox(10, serving, servingUnit);
        HBox.setHgrow(serving, javafx.scene.layout.Priority.ALWAYS);
        editCard.getChildren().addAll(
                sectionHeading("01", "Nutrition details", "Edit the values printed on the label. Empty fields mean unknown."),
                fieldGroup("PRODUCT NAME", name),
                fieldGroup("SERVING BASIS", servingInputs),
                fieldGroup("FOOD CONTEXT  ·  OPTIONAL", foodCategory),
                mutedNote("Food context is selected, never inferred. Intact fruit is different from juice; total sugars are not automatically added sugars."),
                new Separator());

        GridPane nutrients = new GridPane();
        nutrients.setHgap(12);
        nutrients.setVgap(13);
        javafx.scene.layout.ColumnConstraints c1 = new javafx.scene.layout.ColumnConstraints();
        javafx.scene.layout.ColumnConstraints c2 = new javafx.scene.layout.ColumnConstraints();
        c1.setPercentWidth(50);
        c2.setPercentWidth(50);
        nutrients.getColumnConstraints().addAll(c1, c2);
        String[] labels = {"CALORIES", "PROTEIN · G", "CARBS · G", "FAT · G",
                "FIBRE · G", "TOTAL SUGAR · G", "ADDED SUGAR · G",
                "SATURATED FAT · G", "SODIUM · MG"};
        TextField[] fields = {calories, protein, carbs, fat, fibre,
                totalSugar, addedSugar, saturatedFat, sodium};
        for (int i = 0; i < fields.length; i++) {
            nutrients.add(fieldGroup(labels[i], fields[i]), i % 2, i / 2);
        }
        analyze.setText("Analyze nutrition  →");
        analyze.setMaxWidth(Double.MAX_VALUE);
        analyze.setTooltip(new Tooltip("Analyze this label (Command/Ctrl + Enter)"));
        Button bananaDemoButton = actionButton("Try a whole-banana example", "sample-button", this::loadBananaDemo);
        bananaDemoButton.setTooltip(new Tooltip("Loads illustrative per-100-g figures for transparent scoring; not a product scan."));
        editCard.getChildren().addAll(nutrients, buildMicronutrientInputCard(), new Separator(),
                fieldGroup("INGREDIENTS · COMMA SEPARATED", ingredients),
                bananaDemoButton, audit, analyze);

        summaryName = new Label("No product analyzed");
        summaryName.getStyleClass().add("summary-name");
        summaryName.setWrapText(true);
        summaryScore = new Label("—");
        summaryScore.getStyleClass().add("score-value");
        summaryStatus = new Label("READY FOR INPUT");
        summaryStatus.getStyleClass().add("status-pill");

        // Canvas has a FIXED 176x176 coordinate system. Unlike a partial Arc,
        // its layout bounds never change as the score changes, so track and
        // progress always share the exact same centre and radius.
        scoreCanvas = new Canvas(176, 176);
        drawScoreRing(0);
        Label scoreLabel = new Label("/ 100");
        scoreLabel.getStyleClass().add("score-denominator");
        VBox scoreText = new VBox(0, summaryScore, scoreLabel);
        scoreText.setAlignment(Pos.CENTER);
        javafx.scene.layout.StackPane scoreRing =
                new javafx.scene.layout.StackPane(scoreCanvas, scoreText);
        scoreRing.setMinSize(176, 176);
        scoreRing.setPrefSize(176, 176);
        scoreRing.setMaxSize(176, 176);
        scoreRing.getStyleClass().add("score-ring");
        scoreContextNote = mutedNote("Educational prototype · not a health or safety judgment.");
        VBox summaryText = new VBox(12,
                new Label("CURRENT ANALYSIS"), summaryStatus, summaryName,
                scoreContextNote);
        summaryText.getStyleClass().add("summary-text");
        HBox.setHgrow(summaryText, javafx.scene.layout.Priority.ALWAYS);
        HBox scoreHero = new HBox(10, summaryText, scoreRing);
        scoreHero.setAlignment(Pos.CENTER_LEFT);
        scoreHero.getStyleClass().add("score-hero");

        qualityStatus = new Label("QUALITY CHECK / NOT RUN");
        qualityStatus.getStyleClass().add("quality-status");
        qualityHint = mutedNote("Import a label or enter values, then review data quality.");
        qualityHint.setWrapText(true);
        VBox qualityDetails = new VBox(7, new Label("LABEL CONFIDENCE / DATA INTEGRITY"),
                qualityStatus, qualityHint);
        qualityDetails.getStyleClass().add("quality-ribbon");

        completenessValue = new Label("0 / 17");
        completenessValue.getStyleClass().add("data-value");
        Label dataDescription = mutedNote("Known nutrition fields");
        VBox coverage = new VBox(4, completenessValue, dataDescription);
        coverage.getStyleClass().add("coverage-box");

        proteinDisplay = new Label("—");
        carbsDisplay = new Label("—");
        fatDisplay = new Label("—");
        proteinProgress = new ProgressBar(0);
        carbsProgress = new ProgressBar(0);
        fatProgress = new ProgressBar(0);
        VBox macroProfile = new VBox(10,
                new Label("MACRONUTRIENT PROFILE"),
                macroRow("Protein", proteinDisplay, proteinProgress, "protein-bar"),
                macroRow("Carbohydrates", carbsDisplay, carbsProgress, "carbs-bar"),
                macroRow("Fat", fatDisplay, fatProgress, "fat-bar"),
                mutedNote("Bars show each reported macro's share by grams; they are not targets."));
        macroProfile.getStyleClass().add("macro-profile");
        micronutrientCoverage = new Label("0 / 7 reported");
        micronutrientCoverage.getStyleClass().add("micro-count");
        micronutrientAtlas = new FlowPane(10, 10);
        micronutrientAtlas.getStyleClass().add("micro-atlas");
        VBox microSummary = new VBox(12,
                new HBox(12, new Label("MICRONUTRIENT ATLAS"), micronutrientCoverage),
                micronutrientAtlas,
                mutedNote("Amounts per original label serving · not individual nutrition targets. Unknown stays unreported."));
        microSummary.getStyleClass().add("micro-summary");

        requested.setPrefWidth(100);
        HBox requestedRow = new HBox(10, new Label("AMOUNT"), requested, calculate);
        requestedRow.setAlignment(Pos.CENTER_LEFT);
        requestedRow.getStyleClass().add("serving-bar");
        HBox.setHgrow(calculate, javafx.scene.layout.Priority.ALWAYS);
        calculate.setMaxWidth(Double.MAX_VALUE);
        Button copy = actionButton("Copy report", "tool-button", this::copyVisibleReport);
        copy.setTooltip(new Tooltip("Copy the current report (Command/Ctrl + Shift + C)"));
        export.setText("Export .txt");
        exportHtml.setText("Export HTML");
        HBox reportActions = new HBox(10, save, copy, export, exportHtml);
        for (Button b : new Button[]{save, copy, export, exportHtml}) {
            b.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(b, javafx.scene.layout.Priority.ALWAYS);
        }
        scoreFactorText = new Label("A score breakdown will appear after analysis. Missing nutrients stay unknown.");
        scoreFactorText.setWrapText(true);
        scoreFactorText.getStyleClass().add("factor-summary-text");
        VBox scoreMethodCard = new VBox(9,
                new Label("HOW THIS SCORE WAS ESTIMATED"),
                scoreFactorText,
                mutedNote("Transparent v3 heuristic: named micronutrients (capped), fibre, protein, added sugars and explicit food context. Not a validated rating."));
        scoreMethodCard.getStyleClass().add("score-method-card");
        Button scoreMethodButton = actionButton("View scoring methodology", "method-button", this::showScoringMethodology);
        scoreMethodCard.getChildren().add(scoreMethodButton);
        VBox reportCard = new VBox(16,
                sectionHeading("02", "Analysis studio", "Your score, evidence and scan output in one place."),
                scoreHero, scoreMethodCard, coverage, qualityDetails, macroProfile, microSummary,
                new Separator(), new Label("ACTIVITY & RESEARCH OUTPUT"), output,
                requestedRow, reportActions);
        reportCard.getStyleClass().addAll("surface-card", "report-card");
        output.setMinHeight(240);
        VBox.setVgrow(output, javafx.scene.layout.Priority.ALWAYS);

        editCard.setMinWidth(370);
        reportCard.setMinWidth(425);
        editCard.setMaxWidth(Double.MAX_VALUE);
        reportCard.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(editCard, javafx.scene.layout.Priority.ALWAYS);
        HBox.setHgrow(reportCard, javafx.scene.layout.Priority.ALWAYS);
        HBox workspace = new HBox(20, editCard, reportCard);
        workspace.setAlignment(Pos.TOP_LEFT);

        VBox scanCard = captureTile("01 / LABEL OCR", "Scan the nutrition panel",
                "Import a photograph and review extracted values before analysis.", "▤", upload);
        VBox barcodeCard = captureTile("02 / PRODUCT LOOKUP", "Decode a product barcode",
                "Find packaged-food details using Open Food Facts.", "▥", barcode);
        HBox quickActions = new HBox(18, scanCard, barcodeCard);
        for (VBox card : new VBox[]{scanCard, barcodeCard}) {
            card.setMinWidth(350);
            card.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(card, javafx.scene.layout.Priority.ALWAYS);
        }

        VBox libraryCard = toolGroup("03 / YOUR LIBRARY", "Saved products, comparisons and alternatives",
                history, compare, alternatives);
        VBox evidenceCard = toolGroup("04 / INGREDIENT INTELLIGENCE", "Science, review and AI-assisted explanations",
                integrated, chat, risk, screening, research, explain, ask);
        HBox toolRow = new HBox(20, libraryCard, evidenceCard);
        for (VBox card : new VBox[]{libraryCard, evidenceCard}) {
            card.setMinWidth(350);
            card.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(card, javafx.scene.layout.Priority.ALWAYS);
        }

        Label heroEyebrow = new Label("NUTRILENS  /  LABEL INTELLIGENCE PLATFORM");
        heroEyebrow.getStyleClass().add("hero-eyebrow");
        Label heroTitle = new Label("Every label has a story.\nMake it legible.");
        heroTitle.getStyleClass().add("hero-title");
        heroTitle.setWrapText(true);
        Label heroDescription = new Label(
                "From a food label to a transparent nutritional breakdown and ingredient evidence.");
        heroDescription.getStyleClass().add("hero-description");
        heroDescription.setWrapText(true);
        HBox steps = new HBox(8,
                heroStep("01", "Capture"), heroStep("02", "Analyze"), heroStep("03", "Investigate"));
        VBox heroCopy = new VBox(16, heroEyebrow, heroTitle, heroDescription, steps);
        HBox.setHgrow(heroCopy, javafx.scene.layout.Priority.ALWAYS);
        ImageView heroLogo = brandLogo(204);
        heroLogo.getStyleClass().add("hero-logo");
        VBox heroArtwork = new VBox(6,
                new Label("SCAN  /  UNDERSTAND"), heroLogo,
                new Label("NUTRILENS   ·   INTELLIGENCE"));
        heroArtwork.getStyleClass().add("hero-artwork");
        heroArtwork.setAlignment(Pos.CENTER);
        heroArtwork.setMinWidth(260);
        HBox hero = new HBox(20, heroCopy, heroArtwork);
        hero.setAlignment(Pos.CENTER_LEFT);
        hero.getStyleClass().add("hero-banner");
        Button heroImport = actionButton("Scan a label  ↗", "hero-cta", upload::fire);
        Button heroChat = actionButton("Open product chat  ↗", "hero-ghost", chat::fire);
        HBox heroButtons = new HBox(10, heroImport, heroChat);
        heroCopy.getChildren().add(heroButtons);

        knownMetric = new Label("0 / 17");
        savedMetric = new Label("—");
        try { savedMetric.setText(Integer.toString(controller.listSavedAnalyses().size())); }
        catch (java.io.IOException ignored) { savedMetric.setText("Offline"); }
        HBox studioMetrics = new HBox(12,
                insightTile("DATA COMPLETENESS", knownMetric,
                        "Reported nutrition values, not a health score", "metric-teal"),
                insightTile("LOCAL LIBRARY", savedMetric,
                        "Previously saved product analyses", "metric-violet"),
                insightTile("EVIDENCE FIRST", new Label("Reviewed ≠ searched"),
                        "Ingredient risk reports show uncertainty", "metric-amber"));
        studioMetrics.getStyleClass().add("studio-metrics");
        for (Node tile : studioMetrics.getChildren()) HBox.setHgrow(tile, javafx.scene.layout.Priority.ALWAYS);

        Label footer = new Label("NUTRILENS LAB  •  Research transparency first  •  Educational prototype — not medical advice");
        footer.getStyleClass().add("page-footer");
        VBox body = new VBox(22,
                hero,
                studioMetrics,
                sectionHeading("", "Capture a product", "Choose an image source, or enter nutrition values manually."),
                quickActions,
                workspace,
                sectionHeading("", "Explore & compare", "Go deeper with saved products and ingredient evidence."),
                toolRow,
                footer);
        body.getStyleClass().add("app-content");
        body.setMinWidth(830);
        ScrollPane scroller = new ScrollPane(body);
        scroller.setFitToWidth(true);
        scroller.setPannable(true);
        scroller.getStyleClass().add("main-scroll");

        ImageView symbol = brandLogo(58);
        symbol.getStyleClass().add("brand-image");
        Label brandName = new Label("NutriLens");
        brandName.getStyleClass().add("brand-title");
        Label brandTag = new Label("AI  /  INTELLIGENCE LAB");
        brandTag.getStyleClass().add("brand-subtitle");
        HBox brand = new HBox(12, symbol, new VBox(2, brandName, brandTag));
        brand.setAlignment(Pos.CENTER_LEFT);
        Label runtimeChip = new Label("●  LOCAL WORKSPACE");
        runtimeChip.getStyleClass().add("runtime-chip");
        Button modeButton = new Button("☼  Light theme");
        modeButton.getStyleClass().add("theme-button");
        Button headerChat = actionButton("✦  AI Chat", "header-chat-button", chat::fire);
        javafx.scene.layout.Region filler = new javafx.scene.layout.Region();
        HBox.setHgrow(filler, javafx.scene.layout.Priority.ALWAYS);
        HBox header = new HBox(14, brand, filler, runtimeChip, diagnostics, headerChat, modeButton);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("app-header");

        Label navTitle = new Label("WORKSPACE");
        navTitle.getStyleClass().add("sidebar-kicker");
        VBox navGroup = new VBox(9,
                navigationButton("◇  Overview", scroller, body, hero),
                navigationButton("▤  Import & scan", scroller, body, quickActions),
                navigationButton("◉  Nutrition studio", scroller, body, workspace),
                navigationButton("⌕  Ingredient research", scroller, body, evidenceCard),
                navigationButton("▦  My library", scroller, body, libraryCard));
        Label moduleTitle = new Label("QUICK ACTIONS");
        moduleTitle.getStyleClass().add("sidebar-kicker");
        Button sidebarAnalyze = actionButton("↗  Run analysis", "sidebar-action", analyze::fire);
        Button sidebarScan = actionButton("+  Import a label", "sidebar-secondary", upload::fire);
        Button sidebarExport = actionButton("↓  Export current report", "sidebar-secondary", exportHtml::fire);
        Button sidebarReview = actionButton("✓  Review label quality", "sidebar-secondary", audit::fire);
        Button sidebarStatus = actionButton("◎  System connections", "sidebar-secondary", diagnostics::fire);
        Button sidebarChat = actionButton("✦  Product AI chat", "sidebar-secondary", chat::fire);
        VBox sideLinks = new VBox(13, navTitle, navGroup, new Separator(), moduleTitle,
                sidebarAnalyze, sidebarScan, sidebarReview, sidebarChat, sidebarExport, sidebarStatus);
        sideLinks.getStyleClass().add("sidebar-links");
        VBox sideHelp = new VBox(10,
                new Label("BUILT FOR CLARITY"),
                mutedNote("Unreported nutrients stay unknown. Research results are not evidence ratings."));
        sideHelp.getStyleClass().add("sidebar-help");
        javafx.scene.layout.BorderPane sidebar = new javafx.scene.layout.BorderPane();
        ScrollPane sidebarScroll = new ScrollPane(sideLinks);
        sidebarScroll.setFitToWidth(true);
        sidebarScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sidebarScroll.getStyleClass().add("sidebar-scroll");
        sidebar.setCenter(sidebarScroll);
        sidebar.setBottom(sideHelp);
        sidebar.getStyleClass().add("app-sidebar");
        sidebar.setPrefWidth(240);
        sidebar.setMinWidth(240);

        javafx.scene.layout.BorderPane shell = new javafx.scene.layout.BorderPane();
        shell.getStyleClass().add("app-shell");
        shell.setTop(header);
        shell.setLeft(sidebar);
        shell.setCenter(scroller);
        boolean darkTheme = uiPreferences.getBoolean("auroraDarkTheme", true);
        if (darkTheme) shell.getStyleClass().add("dark");
        modeButton.setText(darkTheme ? "☼  Light theme" : "☾  Dark theme");
        modeButton.setOnAction(event -> {
            boolean isDark = shell.getStyleClass().contains("dark");
            if (isDark) shell.getStyleClass().remove("dark");
            else shell.getStyleClass().add("dark");
            uiPreferences.putBoolean("auroraDarkTheme", !isDark);
            modeButton.setText(isDark ? "☾  Dark theme" : "☼  Light theme");
            if (chatStage != null && chatStage.isShowing()) {
                var chatClasses = chatStage.getScene().getRoot().getStyleClass();
                if (isDark) chatClasses.remove("dark");
                else if (!chatClasses.contains("dark")) chatClasses.add("dark");
            }
        });
        controller.facade().addObserver(message -> Platform.runLater(() ->
                output.appendText("[Progress] " + message + "\n")));
        installFormDirtyTracking();
        Scene scene = new Scene(shell, 1500, 960);
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.ENTER, KeyCombination.SHORTCUT_DOWN), analyze::fire);
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.S, KeyCombination.SHORTCUT_DOWN), save::fire);
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.C, KeyCombination.SHORTCUT_DOWN,
                        KeyCombination.SHIFT_DOWN), copy::fire);
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.I, KeyCombination.SHORTCUT_DOWN,
                        KeyCombination.SHIFT_DOWN), chat::fire);
        java.net.URL css = getClass().getResource("/ca/yorku/nutrilens/ui/nutrilens.css");
        if (css != null) scene.getStylesheets().add(css.toExternalForm());
        stage.setScene(scene);
        stage.setTitle("NutriLens — Intelligence Workspace");
        var iconUrl = getClass().getResource("/ca/yorku/nutrilens/ui/nutrilens-logo-128.png");
        if (iconUrl != null) stage.getIcons().add(new Image(iconUrl.toExternalForm()));
        stage.setMinWidth(1160);
        stage.setMinHeight(720);
        updateAnalysisSummary();
        stage.show();
    }

    private Label mutedNote(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add("muted-note");
        return label;
    }

    private VBox sectionHeading(String index, String title, String subtitle) {
        Label eyebrow = new Label(index.isBlank() ? "NUTRILENS / WORKSPACE" : "SECTION " + index);
        eyebrow.getStyleClass().add("section-index");
        Label heading = new Label(title);
        heading.getStyleClass().add("section-heading");
        Label description = mutedNote(subtitle);
        return new VBox(5, eyebrow, heading, description);
    }

    private HBox heroStep(String number, String label) {
        Label text = new Label(number + "  /  " + label);
        text.getStyleClass().add("hero-step");
        return new HBox(text);
    }

    private VBox captureTile(String kicker, String title, String description,
            String glyph, Button action) {
        Label icon = new Label(glyph);
        icon.getStyleClass().add("capture-symbol");
        Label eyebrow = new Label(kicker);
        eyebrow.getStyleClass().add("capture-kicker");
        Label headline = new Label(title);
        headline.getStyleClass().add("capture-title");
        Label desc = mutedNote(description);
        desc.setWrapText(true);
        VBox copy = new VBox(6, eyebrow, headline, desc);
        HBox.setHgrow(copy, javafx.scene.layout.Priority.ALWAYS);
        HBox top = new HBox(15, icon, copy);
        top.setAlignment(Pos.TOP_LEFT);
        action.setMaxWidth(Double.MAX_VALUE);
        action.getStyleClass().add("capture-button");
        VBox tile = new VBox(16, top, action);
        tile.getStyleClass().add("capture-tile");
        return tile;
    }

    private VBox macroRow(String label, Label amount, ProgressBar bar, String css) {
        Label title = new Label(label);
        title.getStyleClass().add("macro-label");
        amount.getStyleClass().add("macro-value");
        javafx.scene.layout.Region spacer = new javafx.scene.layout.Region();
        HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);
        HBox titleRow = new HBox(title, spacer, amount);
        bar.setMaxWidth(Double.MAX_VALUE);
        bar.getStyleClass().addAll("macro-bar", css);
        return new VBox(5, titleRow, bar);
    }

    private Button navigationButton(String label, ScrollPane scroll,
            VBox content, Node section) {
        Button button = new Button(label);
        button.getStyleClass().add("nav-link");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(event -> {
            Platform.runLater(() -> {
                Bounds bounds = content.sceneToLocal(section.localToScene(section.getBoundsInLocal()));
                double travel = content.getHeight() - scroll.getViewportBounds().getHeight();
                if (travel > 0) {
                    double position = Math.max(0, Math.min(1, (bounds.getMinY() - 12) / travel));
                    scroll.setVvalue(position);
                }
            });
        });
        return button;
    }

    private void copyVisibleReport() {
        if (output.getText().isBlank()) {
            summaryStatus.setText("No report to copy");
            return;
        }
        ClipboardContent contents = new ClipboardContent();
        contents.putString(output.getText());
        Clipboard.getSystemClipboard().setContent(contents);
        summaryStatus.setText("Report copied to clipboard");
    }

    private ImageView brandLogo(double size) {
        var url = getClass().getResource("/ca/yorku/nutrilens/ui/nutrilens-logo-512.png");
        ImageView view = new ImageView();
        if (url != null) view.setImage(new Image(url.toExternalForm()));
        view.setFitHeight(size);
        view.setFitWidth(size);
        view.setPreserveRatio(true);
        view.setSmooth(true);
        view.setAccessibleText("NutriLens scanner, leaf and aperture logo");
        return view;
    }

    private VBox insightTile(String label, Label metric, String detail, String accentClass) {
        Label eyebrow = new Label(label);
        eyebrow.getStyleClass().add("metric-eyebrow");
        metric.getStyleClass().addAll("metric-number", accentClass);
        Label desc = mutedNote(detail);
        VBox tile = new VBox(8, eyebrow, metric, desc);
        tile.getStyleClass().add("insight-tile");
        tile.setMaxWidth(Double.MAX_VALUE);
        return tile;
    }

    private void updateNutrientProfile() {
        if (completenessValue == null) return;
        if (last == null) {
            completenessValue.setText("0 / 17");
            if (knownMetric != null) knownMetric.setText("0 / 17");
            updateMicronutrientAtlas(Micronutrients.empty());
            for (Label value : new Label[]{proteinDisplay, carbsDisplay, fatDisplay})
                value.setText("—");
            for (ProgressBar bar : new ProgressBar[]{proteinProgress, carbsProgress, fatProgress})
                bar.setProgress(0);
            return;
        }
        NutritionDashboardMetrics metrics =
                NutritionDashboardMetrics.from(last.product().nutrition());
        completenessValue.setText(metrics.knownNutrients() + " / " + metrics.totalNutrients());
        if (knownMetric != null) knownMetric.setText(
                metrics.knownNutrients() + " / " + metrics.totalNutrients());
        updateMicronutrientAtlas(last.product().nutrition().micronutrients());
        Double[] values = {metrics.proteinG(), metrics.carbohydrateG(), metrics.fatG()};
        double[] shares = {metrics.proteinShare(), metrics.carbohydrateShare(), metrics.fatShare()};
        Label[] labels = {proteinDisplay, carbsDisplay, fatDisplay};
        ProgressBar[] bars = {proteinProgress, carbsProgress, fatProgress};
        for (int i = 0; i < values.length; i++) {
            Double value = values[i];
            labels[i].setText(value == null ? "Unknown" :
                    String.format(java.util.Locale.ROOT, "%.1f g", value));
            bars[i].setProgress(shares[i]);
        }
    }

    private void styleDialog(Dialog<?> dialog) {
        java.net.URL css = getClass().getResource("/ca/yorku/nutrilens/ui/nutrilens.css");
        if (css != null) dialog.getDialogPane().getStylesheets().add(css.toExternalForm());
        dialog.getDialogPane().getStyleClass().add("nutrilens-dialog");
        if (uiPreferences.getBoolean("auroraDarkTheme", true))
            dialog.getDialogPane().getStyleClass().add("dark");
    }

    private Button actionButton(String label, String cssClass, Runnable action) {
        Button button = new Button(label);
        button.getStyleClass().add(cssClass);
        button.setOnAction(event -> action.run());
        return button;
    }

    private VBox heading(String title, String subtitle) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("section-title");
        Label subtitleLabel = new Label(subtitle);
        subtitleLabel.getStyleClass().add("section-subtitle");
        subtitleLabel.setWrapText(true);
        return new VBox(6, titleLabel, subtitleLabel);
    }

    private VBox fieldGroup(String title, javafx.scene.Node control) {
        Label label = new Label(title);
        label.getStyleClass().add("field-label");
        if (control instanceof javafx.scene.control.Control c) c.setMaxWidth(Double.MAX_VALUE);
        VBox field = new VBox(7, label, control);
        field.setMaxWidth(Double.MAX_VALUE);
        return field;
    }

    private VBox toolGroup(String title, String description, Button... buttons) {
        VBox card = new VBox(10, heading(title, description));
        card.getStyleClass().addAll("surface-card", "tool-card");
        for (Button button : buttons) {
            button.setMaxWidth(Double.MAX_VALUE);
            button.setWrapText(true);
            card.getChildren().add(button);
        }
        return card;
    }

    /** Draw a stable, concentric score ring; Arc nodes have changing layout bounds. */
    private void drawScoreRing(int score) {
        if (scoreCanvas == null) return;
        GraphicsContext g = scoreCanvas.getGraphicsContext2D();
        double extent = 360.0 * Math.max(0, Math.min(100, score)) / 100.0;
        double x = 18, y = 18, size = 140;
        g.clearRect(0, 0, scoreCanvas.getWidth(), scoreCanvas.getHeight());
        g.setLineWidth(13);
        g.setLineCap(StrokeLineCap.ROUND);
        g.setStroke(Color.web("#29466A"));
        g.strokeOval(x, y, size, size);
        g.setStroke(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#48EACA")),
                new Stop(0.55, Color.web("#55C9F7")),
                new Stop(1, Color.web("#AA8BFF"))));
        if (extent >= 359.99) g.strokeOval(x, y, size, size);
        else if (extent > 0.0) g.strokeArc(x, y, size, size, 90, -extent, ArcType.OPEN);
    }

    private String scoreFactorsAsText(ca.yorku.nutrilens.model.ScoreBreakdown score) {
        StringBuilder result = new StringBuilder("Starting from an illustrative reference; ");
        for (var factor : score.contributions().entrySet()) {
            if (factor.getKey().equals("Starting point") || factor.getValue() == 0) continue;
            result.append(factor.getKey()).append(" ")
                    .append(factor.getValue() > 0 ? "+" : "")
                    .append(factor.getValue()).append("  ·  ");
        }
        if (score.provisional()) result.append("Some inputs are missing; result is provisional.");
        else result.append("Based on the supplied values.");
        return result.toString();
    }

    private void showScoringMethodology() {
        Alert dialog = new Alert(Alert.AlertType.INFORMATION);
        dialog.setTitle("NutriLens — Understanding your score");
        dialog.setHeaderText("How the transparent prototype score works");
        dialog.setContentText("Calculated per 100 g or per 100 mL, depending on the product.\n\n"
                + "Starting point: 62. Nutrients reported on the label contribute capped bonuses "
                + "for fibre, protein and specific reported micronutrients (or the old aggregate field if no specifics exist); deductions for added sugars, "
                + "sodium and saturated fat. Whole-food context is only used when you select it.\n\n"
                + "A banana's naturally occurring total sugars do not count as added sugars. "
                + "Calories and ingredient-list length do not automatically reduce a score.\n\n"
                + "Unreported inputs remain unknown, so the score is marked provisional. "
                + "These values are illustrative, not a clinically validated dietary system, "
                + "and should not be used to label foods as good or bad.");
        dialog.getDialogPane().setMinWidth(550);
        styleDialog(dialog);
        dialog.showAndWait();
    }

    private void loadBananaDemo() {
        // Illustrative sample rather than a verified product or nutrition label.
        NutritionFacts example = new NutritionFacts(100, 89.0, 1.1, 22.8, 0.3,
                2.6, null, 0.1, 1.0, null, ServingUnit.GRAMS, 12.2,
                new Micronutrients(8.7, null, 5.0, 0.26, 358.0, 27.0, null));
        Product demo = new Product("Banana (illustrative sample)", example,
                "Banana", FoodCategory.WHOLE_FRUIT_VEGETABLE);
        populateFromProduct(demo);
        last = null;
        updateAnalysisSummary();
        output.setText("Illustrative whole-banana label loaded (per 100 g).\n"
                + "Naturally occurring total sugars are shown separately from added sugars.\n"
                + "Added sugars and some micronutrients are unreported, not zero.\n"
                + "Click Analyze nutrition to see the revised, provisional score.");
    }

    private void updateAnalysisSummary() {
        if (summaryName == null) return;
        if (chatStage != null && chatStage.isShowing()
                && chatAnalysis != null && chatAnalysis != last) {
            chatStage.close();
            controller.resetProductChat();
            chatAnalysis = null;
        }
        if (last == null) {
            summaryName.setText("No product analyzed");
            summaryScore.setText("—");
            summaryStatus.setText("READY FOR INPUT");
            drawScoreRing(0);
            if (scoreFactorText != null) scoreFactorText.setText("Run an analysis to see exactly how the score was estimated.");
            if (scoreContextNote != null) scoreContextNote.setText("Educational prototype · not a health or safety judgment.");
        } else {
            summaryName.setText(last.product().name());
            int score = last.scoreBreakdown().score();
            summaryScore.setText(Integer.toString(score));
            summaryStatus.setText("ANALYSIS READY  ·  " + last.product().nutrition().servingAmount()
                    + " " + last.product().nutrition().servingUnit().symbol());
            drawScoreRing(score);
            if (scoreContextNote != null) scoreContextNote.setText(
                    last.product().foodCategory().displayName()
                    + (last.scoreBreakdown().provisional() ? "  ·  PROVISIONAL DATA" : "  ·  REPORTED DATA"));
            if (scoreFactorText != null) scoreFactorText.setText(scoreFactorsAsText(last.scoreBreakdown()));
        }
        updateNutrientProfile();
        if (qualityStatus != null) {
            if (last != null) displayQualitySummary(qualityService.review(last.product()));
            else if (!"CHANGES NOT ANALYZED".equals(summaryStatus.getText())) {
                qualityStatus.setText("QUALITY CHECK / NOT RUN");
                qualityHint.setText("Input the label values and run Review label quality.");
            }
        }
    }

    private void installFormDirtyTracking() {
        TextField[] fields = {name, serving, calories, protein, carbs, fat, fibre,
                totalSugar, addedSugar, saturatedFat, sodium, microDv,
                vitaminC, vitaminD, calcium, iron, potassium, magnesium, vitaminB12};
        for (TextField field : fields) {
            field.textProperty().addListener((obs, oldValue, newValue) -> markAnalysisStale());
        }
        ingredients.textProperty().addListener((obs, oldValue, newValue) -> markAnalysisStale());
        servingUnit.valueProperty().addListener((obs, oldValue, newValue) -> markAnalysisStale());
        foodCategory.valueProperty().addListener((obs, oldValue, newValue) -> markAnalysisStale());
    }

    /** Expandable-looking, two-column micronutrient editor with unit-specific inputs. */
    private VBox buildMicronutrientInputCard() {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.getColumnConstraints().addAll(
                new javafx.scene.layout.ColumnConstraints(190),
                new javafx.scene.layout.ColumnConstraints(190));
        String[] labels = {"VITAMIN C  ·  MG", "VITAMIN D  ·  MCG", "CALCIUM  ·  MG",
                "IRON  ·  MG", "POTASSIUM  ·  MG", "MAGNESIUM  ·  MG",
                "VITAMIN B12  ·  MCG", "LEGACY SUMMARY · %DV"};
        TextField[] fields = {vitaminC, vitaminD, calcium, iron, potassium,
                magnesium, vitaminB12, microDv};
        for (int i = 0; i < fields.length; i++) {
            fields[i].setPromptText("Not reported");
            grid.add(fieldGroup(labels[i], fields[i]), i % 2, i / 2);
        }
        microDv.setTooltip(new Tooltip("Compatibility field for old records. Ignored in the scoring bonus when named amounts are provided."));
        VBox card = new VBox(11,
                new Label("✧  MICRONUTRIENT ATLAS"),
                mutedNote("Enter quantities as printed, in mg or mcg. No %DV-to-mass guessing. The legacy %DV field is optional."),
                grid);
        card.getStyleClass().add("micro-input-card");
        return card;
    }

    private Micronutrients readMicronutrientInputs() {
        return new Micronutrients(optional(vitaminC), optional(vitaminD),
                optional(calcium), optional(iron), optional(potassium),
                optional(magnesium), optional(vitaminB12));
    }

    private void populateMicronutrientInputs(Micronutrients m) {
        setExtractedValue(vitaminC, m.vitaminCMg());
        setExtractedValue(vitaminD, m.vitaminDMcg());
        setExtractedValue(calcium, m.calciumMg());
        setExtractedValue(iron, m.ironMg());
        setExtractedValue(potassium, m.potassiumMg());
        setExtractedValue(magnesium, m.magnesiumMg());
        setExtractedValue(vitaminB12, m.vitaminB12Mcg());
    }

    private void updateMicronutrientAtlas(Micronutrients m) {
        if (micronutrientAtlas == null) return;
        micronutrientCoverage.setText(m.reportedCount() + " / 7 reported");
        micronutrientAtlas.getChildren().clear();
        for (var entry : m.amounts().entrySet()) {
            String title = entry.getKey();
            String unit = title.endsWith("(mcg)") ? "mcg" : "mg";
            title = title.replace(" (mg)", "").replace(" (mcg)", "");
            Double amount = entry.getValue();
            Label caption = new Label(title.toUpperCase(java.util.Locale.ROOT));
            caption.getStyleClass().add("micro-tile-name");
            Label value = new Label(amount == null ? "—" :
                    String.format(java.util.Locale.ROOT, "%.2f %s", amount, unit));
            value.getStyleClass().add("micro-tile-value");
            if (amount == null) value.getStyleClass().add("micro-unreported");
            VBox tile = new VBox(6, caption, value);
            tile.getStyleClass().add("micro-tile");
            micronutrientAtlas.getChildren().add(tile);
        }
    }

    private String micronutrientText(Micronutrients m) {
        StringBuilder out = new StringBuilder();
        m.amounts().forEach((key, value) ->
                out.append(key).append(": ").append(value == null ? "Not reported" : value).append('\n'));
        return out.toString();
    }

    private void markAnalysisStale() {
        if (populatingForm || last == null) return;
        last = null;
        updateAnalysisSummary();
        summaryStatus.setText("CHANGES NOT ANALYZED");
        if (qualityStatus != null) {
            qualityStatus.setText("REVIEW THE NEW VALUES");
            qualityHint.setText("Changes to a label invalidate the previous score. Run the label review again.");
        }
        output.appendText("\nInput changed — analyze again before saving or comparing.\n");
    }

    private void populateFromProduct(Product product) {
        populatingForm = true;
        try {
            NutritionFacts facts = product.nutrition();
            name.setText(product.name());
            serving.setText(Double.toString(facts.servingAmount()));
            servingUnit.setValue(facts.servingUnit());
            foodCategory.setValue(product.foodCategory());
            setExtractedValue(calories, facts.calories());
            setExtractedValue(protein, facts.proteinG());
            setExtractedValue(carbs, facts.carbohydratesG());
            setExtractedValue(fat, facts.fatG());
            setExtractedValue(fibre, facts.fibreG());
            setExtractedValue(totalSugar, facts.totalSugarG());
            setExtractedValue(addedSugar, facts.addedSugarG());
            setExtractedValue(saturatedFat, facts.saturatedFatG());
            setExtractedValue(sodium, facts.sodiumMg());
            setExtractedValue(microDv, facts.selectedMicronutrientsDvPercent());
            populateMicronutrientInputs(facts.micronutrients());
            ingredients.setText(product.rawIngredients());
        } finally {
            populatingForm = false;
        }
    }
    private Product readDraftProduct() {
        var facts = new NutritionFacts(
                new ServingBasis(Double.parseDouble(serving.getText().trim()), servingUnit.getValue()),
                optional(calories), optional(protein), optional(carbs), optional(fat),
                optional(fibre), optional(addedSugar), optional(saturatedFat),
                optional(sodium), optional(microDv), optional(totalSugar), readMicronutrientInputs());
        return new Product(name.getText(), facts, ingredients.getText(), foodCategory.getValue());
    }

    private void displayQualitySummary(ProductDataQualityService.Review review) {
        if (qualityStatus == null) return;
        qualityStatus.setText(review.status() + "  ·  " + review.present() + "/" + review.possible() + " reported");
        long errors = review.findings().stream().filter(f -> f.level() == ProductDataQualityService.Level.ERROR).count();
        long checks = review.findings().stream().filter(f -> f.level() == ProductDataQualityService.Level.REVIEW).count();
        qualityHint.setText(errors > 0
                ? errors + " inconsistency check(s) require correction before using the score."
                : checks > 0 ? checks + " value(s) or ingredient details need manual review."
                : "No basic inconsistencies detected. Verify the original label when available.");
    }

    private void reviewDraftQuality() {
        try {
            var result = qualityService.review(readDraftProduct());
            displayQualitySummary(result);
            output.setText(result.toPlainText());
        } catch (RuntimeException e) {
            output.setText("Cannot review label: " + e.getMessage() + "\nCheck numeric values and serving units.");
        }
    }

    private void exportHtmlReport(Stage stage) {
        if (last == null) {
            output.appendText("\nAnalyze a product before exporting its designed report.\n");
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export NutriLens visual report");
        chooser.setInitialFileName("nutrilens-analysis.html");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("HTML report", "*.html"));
        File destination = chooser.showSaveDialog(stage);
        if (destination == null) return;
        try {
            new HtmlAnalysisReportService().export(last, destination.toPath());
            summaryStatus.setText("VISUAL REPORT EXPORTED");
            output.appendText("\nHTML report saved. Open in your browser and choose Print → Save as PDF.\n");
        } catch (java.io.IOException | RuntimeException e) {
            output.appendText("\nReport export failed: " + e.getMessage() + "\n");
        }
    }

    private void showSystemDiagnostics() {
        String report = new ServiceDiagnostics().toPlainText();
        Alert dialog = new Alert(Alert.AlertType.INFORMATION);
        dialog.setTitle("NutriLens / System status");
        dialog.setHeaderText("Local service readiness · No secret values shown");
        dialog.setContentText(report);
        styleDialog(dialog);
        dialog.showAndWait();
    }

    private void exportVisibleReport(Stage stage) {
        if (output.getText().isBlank()) {
            new Alert(Alert.AlertType.INFORMATION, "There is no report to export.").showAndWait();
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export NutriLens report");
        chooser.setInitialFileName("nutrilens-report.txt");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text report", "*.txt"));
        File destination = chooser.showSaveDialog(stage);
        if (destination == null) return;
        try {
            new ca.yorku.nutrilens.service.ReportExportService()
                    .exportText(output.getText(), destination.toPath());
            summaryStatus.setText("Report exported");
        } catch (java.io.IOException | IllegalArgumentException error) {
            new Alert(Alert.AlertType.ERROR,
                    "Could not export report: " + error.getMessage()).showAndWait();
        }
    }

    private Double optional(TextField field) {
        return field.getText().isBlank() ? null : Double.valueOf(field.getText().trim());
    }

    private void analyze() {
        try {
            Product draft = readDraftProduct();
            output.clear();
            last = controller.submitProduct(draft);
            updateAnalysisSummary();
            output.appendText("\n" + last.product().name() + " — prototype score "
                    + last.scoreBreakdown().score() + "/100\n");
            output.appendText("Ingredients: " + last.ingredients() + "\n");
            last.scoreBreakdown().contributions().forEach((k, v)
                    -> output.appendText(k + ": " + (v >= 0 ? "+" : "") + v + "\n"));
            output.appendText(last.scoreBreakdown().limitation() + "\n");
            output.appendText("\nMICRONUTRIENTS PER SERVING\n" + micronutrientText(last.product().nutrition().micronutrients()));
        } catch (RuntimeException ex) {
            output.setText("Input error: " + ex.getMessage());
        }
    }

    private void calculate() {

        if (last == null) {
            output.appendText(
                    "Analyze a product first.\n"
            );
            return;
        }

        try {
            double amount = Double.parseDouble(
                    requested.getText().trim()
            );

            // Use the unit of the analyzed product.
            ServingUnit unit = last.product()
                    .nutrition()
                    .servingUnit();

            NutritionFacts result
                    = controller.calculateForServing(
                            last,
                            amount,
                            unit
                    );

            output.appendText(
                    "\nFor " + result.servingAmount()
                    + " " + result.servingUnit().symbol()
                    + ":\n"
                    + "Calories: " + result.calories() + "\n"
                    + "Total sugars: " + (result.totalSugarG() == null ? "unavailable" : result.totalSugarG() + " g") + "\n"
                    + "Protein: " + result.proteinG() + " g\n"
                    + "Carbs: " + result.carbohydratesG() + " g\n"
                    + "Fat: " + result.fatG() + " g\n"
                    + micronutrientText(result.micronutrients())
            );

        } catch (RuntimeException ex) {
            output.appendText(
                    "Input error: " + ex.getMessage() + "\n"
            );
        }
    }

    private void saveAnalysis() {

        // A product must be analyzed before it can be saved.
        if (last == null) {
            output.appendText("Analyze a product before saving.\n");
            return;
        }

        try {
            // Delegate saving to the controller.
            String id = controller.saveAnalysis(last);

            output.appendText(
                    "Successfully saved: " + last.product().name() + "\n"
            );

            output.appendText("Saved analysis ID: " + id + "\n");
            refreshLibraryCount();

        } catch (java.io.IOException ex) {

            output.appendText(
                    "Error saving analysis: " + ex.getMessage() + "\n"
            );
        }
    }

    private void refreshLibraryCount() {
        if (savedMetric == null) return;
        try {
            savedMetric.setText(Integer.toString(controller.listSavedAnalyses().size()));
        } catch (java.io.IOException e) {
            savedMetric.setText("Offline");
        }
    }

    private void showHistory() {
        refreshLibraryCount();
        try {
            var saved = controller.listSavedAnalyses();

            if (saved.isEmpty()) {
                new Alert(
                        Alert.AlertType.INFORMATION,
                        "No saved analyses found."
                ).showAndWait();
                return;
            }

            // Searchable product library: filter without mutating JSON history.
            ListView<SavedAnalysis> list = new ListView<>();
            javafx.collections.transformation.FilteredList<SavedAnalysis> visible =
                    new javafx.collections.transformation.FilteredList<>(
                        javafx.collections.FXCollections.observableArrayList(saved), item -> true);
            TextField search = new TextField();
            search.setPromptText("Search saved products or ingredients...");
            search.textProperty().addListener((obs, previous, query) -> {
                String term = query == null ? "" : query.strip().toLowerCase(java.util.Locale.ROOT);
                visible.setPredicate(item -> term.isBlank()
                    || item.analysis().product().name().toLowerCase(java.util.Locale.ROOT).contains(term)
                    || item.analysis().product().rawIngredients().toLowerCase(java.util.Locale.ROOT).contains(term));
            });
            list.setItems(visible);
            list.setPrefSize(520, 340);

            // Customize how each saved product appears
            list.setCellFactory(view -> new ListCell<>() {
                @Override
                protected void updateItem(
                        SavedAnalysis item, boolean empty) {

                    super.updateItem(item, empty);

                    if (empty || item == null) {
                        setText(null);
                    } else {
                        setText(
                                item.analysis().product().name()
                                + " | Score: "
                                + item.analysis().scoreBreakdown().score()
                                + "/100 | " + item.savedAt()
                        );
                    }
                }
            });

            // Create history pop-up window
            Dialog<ButtonType> dialog = new Dialog<>();
            styleDialog(dialog);
            dialog.setTitle("Saved Product History");
            dialog.setHeaderText("Find, reopen or remove a saved product");
            VBox historyContent = new VBox(11, search, list);
            historyContent.setPrefWidth(570);
            dialog.getDialogPane().setContent(historyContent);

            ButtonType openButton = new ButtonType(
                    "Open", ButtonBar.ButtonData.OK_DONE
            );

            ButtonType deleteButton = new ButtonType(
                    "Delete", ButtonBar.ButtonData.OTHER
            );

            dialog.getDialogPane().getButtonTypes().addAll(
                    openButton, deleteButton, ButtonType.CANCEL
            );

            // Disable actions until a product is selected
            dialog.getDialogPane().lookupButton(openButton)
                    .disableProperty().bind(
                            list.getSelectionModel()
                                    .selectedItemProperty().isNull()
                    );

            dialog.getDialogPane().lookupButton(deleteButton)
                    .disableProperty().bind(
                            list.getSelectionModel()
                                    .selectedItemProperty().isNull()
                    );

            var result = dialog.showAndWait();

            if (result.isEmpty()) {
                return;
            }

            SavedAnalysis selected
                    = list.getSelectionModel().getSelectedItem();

            if (selected == null) {
                return;
            }

            // Reopen the previously calculated analysis
            if (result.get() == openButton) {
                last = selected.analysis();
                populateFromProduct(last.product());
                updateAnalysisSummary();
                displaySavedAnalysis(last);
            } // Delete a saved analysis after confirmation
            else if (result.get() == deleteButton) {

                Alert confirm = new Alert(
                        Alert.AlertType.CONFIRMATION,
                        "Delete " + selected.analysis().product().name()
                        + " from history?",
                        ButtonType.YES,
                        ButtonType.NO
                );
                styleDialog(confirm);

                if (confirm.showAndWait()
                        .filter(button -> button == ButtonType.YES)
                        .isPresent()) {

                    boolean deleted
                            = controller.deleteSavedAnalysis(selected.id());

                    if (deleted) {
                        refreshLibraryCount();
                        output.appendText(
                                "\nDeleted saved product: "
                                + selected.analysis().product().name()
                                + "\n"
                        );
                    }
                }
            }

        } catch (java.io.IOException ex) {
            output.appendText(
                    "History error: " + ex.getMessage() + "\n"
            );
        }
    }

    private void displaySavedAnalysis(ProductAnalysis analysis) {

        StringBuilder result = new StringBuilder();

        result.append("REOPENED SAVED ANALYSIS\n\n");

        result.append("Product: ")
                .append(analysis.product().name())
                .append("\n");

        result.append("Score: ")
                .append(analysis.scoreBreakdown().score())
                .append("/100\n");
        if (analysis.scoreBreakdown().contributions().containsKey("Base"))
            result.append("LEGACY SCORE — re-analyze this product to use current v3 scoring.\n");
        result.append("\n");

        result.append("Total sugars per serving: ")
                .append(analysis.product().nutrition().totalSugarG() == null
                        ? "unavailable" : analysis.product().nutrition().totalSugarG() + " g")
                .append("\n");
        result.append("Ingredients: ")
                .append(analysis.ingredients())
                .append("\n\n");

        result.append("Score Breakdown:\n");

        analysis.scoreBreakdown().contributions()
                .forEach((factor, value) -> {
                    result.append(factor)
                            .append(": ")
                            .append(value >= 0 ? "+" : "")
                            .append(value)
                            .append("\n");
                });

        result.append("\n")
                .append(analysis.scoreBreakdown().limitation());

        output.setText(result.toString());
    }

    private void compareSavedProducts() {

        try {
            var saved = controller.listSavedAnalyses();

            if (saved.size() < 2) {
                new Alert(
                        Alert.AlertType.INFORMATION,
                        "You need at least two saved products to compare."
                ).showAndWait();
                return;
            }

            // Create selection options
            var options = new java.util.ArrayList<String>();

            for (int i = 0; i < saved.size(); i++) {
                options.add(
                        (i + 1) + ") "
                        + saved.get(i).analysis().product().name()
                );
            }

            // Create product selection controls
            ComboBox<String> firstBox = new ComboBox<>();
            ComboBox<String> secondBox = new ComboBox<>();

            firstBox.getItems().addAll(options);
            secondBox.getItems().addAll(options);

            firstBox.setPromptText("Choose first product");
            secondBox.setPromptText("Choose second product");

            firstBox.setMaxWidth(Double.MAX_VALUE);
            secondBox.setMaxWidth(Double.MAX_VALUE);

            VBox selection = new VBox(12,
                    new Label("Product A:"),
                    firstBox,
                    new Label("Product B:"),
                    secondBox
            );

            selection.setPadding(new Insets(10));

            // Create selection dialog
            Dialog<ButtonType> dialog = new Dialog<>();
            styleDialog(dialog);
            dialog.setTitle("Compare Saved Products");
            dialog.setHeaderText("Select two products to compare");

            ButtonType compareAction = new ButtonType(
                    "Compare", ButtonBar.ButtonData.OK_DONE
            );

            dialog.getDialogPane().getButtonTypes().addAll(
                    compareAction,
                    ButtonType.CANCEL
            );

            dialog.getDialogPane().setContent(selection);

            // Prevent comparing before both products are selected
            dialog.getDialogPane()
                    .lookupButton(compareAction)
                    .disableProperty()
                    .bind(
                            firstBox.valueProperty().isNull()
                                    .or(secondBox.valueProperty().isNull())
                    );

            var response = dialog.showAndWait();

            if (response.isEmpty()
                    || response.get() != compareAction) {
                return;
            }

            int firstIndex
                    = firstBox.getSelectionModel().getSelectedIndex();

            int secondIndex
                    = secondBox.getSelectionModel().getSelectedIndex();

            if (firstIndex == secondIndex) {
                new Alert(
                        Alert.AlertType.WARNING,
                        "Please select two different saved products."
                ).showAndWait();
                return;
            }

            // Delegate comparison to the controller
            ComparisonResult comparison
                    = controller.compareSavedAnalyses(
                            saved.get(firstIndex).id(),
                            saved.get(secondIndex).id()
                    );

            // Display the comparison
            displayComparison(comparison);

        } catch (java.io.IOException
                | IllegalArgumentException ex) {

            new Alert(
                    Alert.AlertType.ERROR,
                    "Comparison failed: " + ex.getMessage()
            ).showAndWait();
        }
    }

    private void displayComparison(ComparisonResult comparison) {

        Stage comparisonStage = new Stage();
        comparisonStage.setTitle("NutriLens AI - Product Comparison");

        // Create the nutrition comparison table
        GridPane table = new GridPane();

        table.setHgap(24);
        table.setVgap(12);
        table.setPadding(new Insets(15));

        Label nutrientHeader = new Label("Nutrient (per 100 "
                + comparison.normalizationUnit().symbol() + ")");

        Label firstHeader = new Label(
                comparison.firstProduct()
                + "\nScore: " + comparison.firstScore() + "/100"
        );

        Label secondHeader = new Label(
                comparison.secondProduct()
                + "\nScore: " + comparison.secondScore() + "/100"
        );

        nutrientHeader.setStyle("-fx-font-weight: bold;");
        firstHeader.setStyle("-fx-font-weight: bold;");
        secondHeader.setStyle("-fx-font-weight: bold;");

        table.add(nutrientHeader, 0, 0);
        table.add(firstHeader, 1, 0);
        table.add(secondHeader, 2, 0);

        int row = 1;

        // Populate nutrition values
        for (var entry : comparison.nutrientsPer100g().entrySet()) {

            var pair = entry.getValue();

            table.add(new Label(entry.getKey()), 0, row);

            table.add(
                    new Label(formatNutrient(pair.first())),
                    1, row
            );

            table.add(
                    new Label(formatNutrient(pair.second())),
                    2, row
            );

            row++;
        }

        // Ingredient comparison
        Label shared = new Label(
                "Shared ingredients: "
                + String.join(", ", comparison.sharedIngredients())
        );

        Label onlyFirst = new Label(
                "Only in " + comparison.firstProduct() + ": "
                + String.join(", ", comparison.onlyInFirst())
        );

        Label onlySecond = new Label(
                "Only in " + comparison.secondProduct() + ": "
                + String.join(", ", comparison.onlyInSecond())
        );

        shared.setWrapText(true);
        onlyFirst.setWrapText(true);
        onlySecond.setWrapText(true);

        VBox content = new VBox(15,
                new Label("NUTRITION COMPARISON"),
                table,
                new Separator(),
                new Label("INGREDIENT COMPARISON"),
                shared,
                onlyFirst,
                onlySecond
        );

        content.setPadding(new Insets(28));
        content.getStyleClass().add("comparison-content");
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("main-scroll");
        javafx.scene.layout.BorderPane comparisonShell = new javafx.scene.layout.BorderPane(scroll);
        comparisonShell.getStyleClass().add("app-shell");
        if (uiPreferences.getBoolean("auroraDarkTheme", true))
            comparisonShell.getStyleClass().add("dark");
        Scene comparisonScene = new Scene(comparisonShell, 860, 600);
        java.net.URL css = getClass().getResource("/ca/yorku/nutrilens/ui/nutrilens.css");
        if (css != null) comparisonScene.getStylesheets().add(css.toExternalForm());
        comparisonStage.setScene(comparisonScene);

        comparisonStage.show();
    }

// Display unavailable values safely
    private String formatNutrient(Double value) {
        if (value == null) {
            return "Unavailable";
        }

        return String.format(
                java.util.Locale.ROOT, "%.2f", value
        );
    }

    private void uploadFoodLabel(Stage stage, Button uploadButton) {

        // Open the system file picker.
        FileChooser chooser = new FileChooser();

        chooser.setTitle("Select a Food Label Image");

        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "Image Files",
                        "*.png", "*.jpg", "*.jpeg",
                        "*.tif", "*.tiff", "*.bmp"
                )
        );

        File file = chooser.showOpenDialog(stage);

        // User cancelled selection.
        if (file == null) {
            return;
        }

        output.setText("Scanning image: "
                + file.getName() + "\n");

        uploadButton.setDisable(true);

        // Run OCR in the background so the GUI stays responsive.
        Task<LabelScanResult> task = new Task<>() {

            @Override
            protected LabelScanResult call() throws Exception {
                return controller.scanLabel(file.toPath());
            }
        };

        // Handle successful OCR.
        task.setOnSucceeded(event -> {

            uploadButton.setDisable(false);

            LabelScanResult result = task.getValue();

            ParsedNutritionLabel parsed = result.parsed();

            last = null;
            updateAnalysisSummary();
            // OCR does not establish whether a product is an intact whole food.
            // Avoid carrying a category from the previously analyzed product.
            foodCategory.setValue(FoodCategory.UNSPECIFIED);
            // Never assume the previous product name is correct.
            name.clear();

            // Populate existing nutrition fields.
            if (parsed.servingGrams() != null) {

                serving.setText(
                        Double.toString(parsed.servingGrams())
                );

                servingUnit.setValue(ServingUnit.GRAMS);

            } else if (parsed.servingMillilitres() != null) {

                serving.setText(
                        Double.toString(parsed.servingMillilitres())
                );

                servingUnit.setValue(
                        ServingUnit.MILLILITRES
                );

            } else {

                serving.clear();
                servingUnit.setValue(ServingUnit.GRAMS);
            }

            setExtractedValue(calories, parsed.calories());
            setExtractedValue(protein, parsed.proteinG());
            setExtractedValue(carbs, parsed.carbohydratesG());
            setExtractedValue(fat, parsed.fatG());

            setExtractedValue(fibre, parsed.fibreG());

            setExtractedValue(
                    totalSugar,
                    parsed.totalSugarG()
            );

            setExtractedValue(
                    addedSugar,
                    parsed.addedSugarG()
            );

            setExtractedValue(saturatedFat, parsed.saturatedFatG());
            setExtractedValue(sodium, parsed.sodiumMg());

            // OCR now recognizes literal micronutrient amounts; %DV-only
            // entries remain unreported rather than being converted blindly.
            microDv.clear();
            populateMicronutrientInputs(parsed.micronutrients());

            ingredients.setText(parsed.rawIngredients());

            last = null;
            updateAnalysisSummary();
            summaryStatus.setText("Review OCR values");

            output.setText(
                    "OCR SCAN COMPLETE\n\n"
                    + "Confidence: "
                    + String.format("%.1f", result.ocr().confidence())
                    + "%\n\n"
                    + "Review and correct the extracted fields.\n"
                    + "Enter the product name before analyzing.\n\n"
                    + "--- ORIGINAL OCR TEXT ---\n"
                    + result.ocr().rawText()
            );

            if (result.ocr().lowConfidence()) {
                new Alert(
                        Alert.AlertType.WARNING,
                        "OCR confidence is low. "
                        + "Carefully review the extracted values."
                ).showAndWait();
            }
        });

        // Handle OCR failures.
        task.setOnFailed(event -> {

            uploadButton.setDisable(false);

            Throwable error = task.getException();

            output.setText(
                    "Image scanning failed: "
                    + (error == null
                            ? "Unknown error"
                            : error.getMessage())
            );
        });

        // Start background OCR processing.
        Thread thread = new Thread(task, "nutrilens-ocr");

        thread.setDaemon(true);
        thread.start();
    }

    private void setExtractedValue(
            TextField field, Double value) {

        // Missing values must remain blank.
        if (value == null) {
            field.clear();
        } else {
            field.setText(Double.toString(value));
        }
    }

    private void scanBarcodeImage(
            Stage stage,
            Button scanBarcodeButton) {

        FileChooser chooser = new FileChooser();

        chooser.setTitle("Select Product Barcode Image");

        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "Image Files",
                        "*.png", "*.jpg", "*.jpeg", "*.bmp"
                )
        );

        File file = chooser.showOpenDialog(stage);

        if (file == null) {
            return;
        }

        scanBarcodeButton.setDisable(true);

        // Prevent a previous product from being saved
        // while a different product is being scanned.
        last = null;
        updateAnalysisSummary();

        output.setText(
                "Scanning barcode image: "
                + file.getName() + "\n"
        );

        Task<BarcodeLookupResult> task = new Task<>() {

            @Override
            protected BarcodeLookupResult call()
                    throws Exception {

                // Step 1: Read the barcode from the image.
                String barcode = controller.scanBarcode(
                        file.toPath()
                );

                updateMessage(
                        "Detected barcode: " + barcode
                );

                // Step 2: Use the existing Open Food Facts
                // integration and scoring engine.
                ProductAnalysis analysis
                        = controller.analyzeBarcode(barcode);

                return new BarcodeLookupResult(
                        barcode,
                        analysis
                );
            }
        };

        task.setOnSucceeded(event -> {

            scanBarcodeButton.setDisable(false);

            BarcodeLookupResult result
                    = task.getValue();

            displayBarcodeAnalysis(result);
        });

        task.setOnFailed(event -> {

            scanBarcodeButton.setDisable(false);

            Throwable error = task.getException();

            output.setText(
                    "Barcode lookup failed.\n"
                    + task.getMessage() + "\n"
                    + (error == null
                            ? "Unknown error"
                            : error.getMessage())
            );
        });

        Thread thread = new Thread(
                task,
                "nutrilens-barcode"
        );

        thread.setDaemon(true);
        thread.start();
    }

    private void displayBarcodeAnalysis(
            BarcodeLookupResult result) {

        last = result.analysis();

        Product product = last.product();

        NutritionFacts facts = product.nutrition();

        populateFromProduct(product);
        updateAnalysisSummary();

        // Display the analysis result.
        output.setText(
                "BARCODE SCAN COMPLETE\n\n"
                + "Barcode: " + result.barcode() + "\n"
                + "Product: " + product.name() + "\n\n"
                + "NUTRITIONAL SCORE: "
                + last.scoreBreakdown().score()
                + "/100\n\n"
                + "SCORE BREAKDOWN:\n"
        );

        last.scoreBreakdown().contributions()
                .forEach((key, value) -> {

                    output.appendText(
                            key + ": "
                            + (value >= 0 ? "+" : "")
                            + value + "\n"
                    );
                });

        output.appendText(
                "\n"
                + last.scoreBreakdown().limitation()
                + "\n\n"
                + "Review the imported nutrition values "
                + "before saving.\n"
        );
    }

    /** F05: Retrieve real article metadata independently of OpenAI credits. */
    private void findResearch(Button button) {
        TextInputDialog dialog = new TextInputDialog();
        styleDialog(dialog);
        dialog.setTitle("NutriLens AI — PubMed Research");
        dialog.setHeaderText("Search food-related research about an ingredient");
        dialog.setContentText("Ingredient name (sent to PubMed):");
        dialog.showAndWait().map(String::strip).filter(s -> !s.isBlank())
                .ifPresent(ingredient -> {
                    button.setDisable(true);
                    output.appendText("\nSearching PubMed for: " + ingredient + "...\n");
                    Task<List<ResearchCitation>> task = new Task<>() {
                        @Override
                        protected List<ResearchCitation> call() throws Exception {
                            return controller.findIngredientResearch(ingredient);
                        }
                    };
                    task.setOnSucceeded(event -> {
                        button.setDisable(false);
                        List<ResearchCitation> citations = task.getValue();
                        output.appendText("\n--- PUBMED RESEARCH: " + ingredient + " ---\n");
                        if (citations.isEmpty()) {
                            output.appendText("No matching food-related articles found. "
                                    + "That does not establish safety or harm.\n");
                        } else {
                            int number = 1;
                            for (ResearchCitation citation : citations) {
                                output.appendText(number++ + ". " + citation.title() + "\n"
                                        + "   " + citation.journal() + " (" + citation.publicationDate() + ")\n"
                                        + "   PMID " + citation.pmid() + " — " + citation.url() + "\n");
                            }
                        }
                        output.appendText("Titles are search results, not evidence grading "
                                + "or proof of safety. Read the full studies before drawing conclusions.\n");
                    });
                    task.setOnFailed(event -> {
                        button.setDisable(false);
                        Throwable problem = task.getException();
                        output.appendText("\nPubMed lookup unavailable: "
                                + (problem == null ? "Unknown error" : problem.getMessage()) + "\n");
                    });
                    Thread worker = new Thread(task, "nutrilens-pubmed-research");
                    worker.setDaemon(true);
                    worker.start();
                });
    }

    /** Structured, reviewed assessment; does not call the LLM or PubMed. */
    private void assessIngredientRisk(Button button) {
        TextInputDialog dialog = new TextInputDialog();
        styleDialog(dialog);
        dialog.setTitle("NutriLens AI — Ingredient Risk Assessment");
        dialog.setHeaderText("Review ingredient concerns and supporting evidence");
        dialog.setContentText("Ingredient name (try Citric acid):");
        dialog.showAndWait().map(String::strip).filter(value -> !value.isBlank())
                .ifPresent(ingredient -> {
                    try {
                        IngredientRiskReport report = controller.assessIngredientRisk(ingredient);
                        output.setText(report.toPlainText());
                    } catch (IllegalArgumentException error) {
                        new Alert(Alert.AlertType.WARNING, error.getMessage()).showAndWait();
                    }
                });
    }

    /** Single ingredient evidence workflow; AI is optional and never blocks the report. */
    private void investigateIngredient(Button button) {
        String suggested = (last != null && !last.ingredients().isEmpty())
                ? last.ingredients().get(0).name() : "Citric acid";
        TextInputDialog dialog = new TextInputDialog(suggested);
        styleDialog(dialog);
        dialog.setTitle("NutriLens AI — Integrated Ingredient Review");
        dialog.setHeaderText("Reviewed risks + current PubMed search + optional AI summary");
        dialog.setContentText("Ingredient name:");
        dialog.showAndWait().map(String::strip).filter(v -> !v.isBlank()).ifPresent(ingredient -> {
            Alert choice = new Alert(Alert.AlertType.CONFIRMATION);
            styleDialog(choice);
            choice.setTitle("Optional AI synthesis");
            choice.setHeaderText("Include an AI explanation?");
            choice.setContentText("Evidence-only mode needs no OpenAI credits. "
                    + "AI synthesis makes a paid API request and may be unavailable.");
            ButtonType evidenceOnly = new ButtonType("Evidence only", ButtonBar.ButtonData.NO);
            ButtonType withAi = new ButtonType("Include AI", ButtonBar.ButtonData.YES);
            choice.getButtonTypes().setAll(evidenceOnly, withAi, ButtonType.CANCEL);
            var selection = choice.showAndWait();
            if (selection.isEmpty() || selection.get() == ButtonType.CANCEL) return;
            boolean useAi = selection.get() == withAi;

            button.setDisable(true);
            output.setText("Preparing integrated ingredient report for " + ingredient + "...\n");
            Task<IngredientEvidenceBrief> task = new Task<>() {
                @Override
                protected IngredientEvidenceBrief call() throws Exception {
                    return controller.investigateIngredient(ingredient, useAi);
                }
            };
            task.setOnSucceeded(event -> {
                button.setDisable(false);
                output.setText(task.getValue().toPlainText());
            });
            task.setOnFailed(event -> {
                button.setDisable(false);
                Throwable error = task.getException();
                output.setText("Integrated review unavailable: "
                        + (error == null ? "Unknown error" : error.getMessage()) + "\n");
            });
            Thread thread = new Thread(task, "nutrilens-integrated-evidence");
            thread.setDaemon(true);
            thread.start();
        });
    }

    private void showSavedAlternatives() {
        if (last == null) {
            output.appendText("\nAnalyze or reopen a product first.\n");
            return;
        }
        try {
            var suggestions = controller.recommendSavedAlternatives(last);
            StringBuilder text = new StringBuilder("--- SAVED ALTERNATIVES ---\n")
                    .append("Candidates only from your saved history; not a market search.\n\n");
            if (suggestions.isEmpty()) {
                text.append("No comparable saved products with enough known nutrients.\n");
            } else {
                for (int i = 0; i < suggestions.size(); i++) {
                    text.append(i + 1).append(") ")
                        .append(suggestions.get(i).toPlainText()).append("\n\n");
                }
            }
            output.setText(text.toString());
        } catch (java.io.IOException e) {
            output.setText("Saved alternatives unavailable: " + e.getMessage());
        }
    }

    private void screenProductIngredients() {
        if (last == null) {
            output.appendText("\nAnalyze or reopen a product first.\n");
            return;
        }
        output.setText(controller.screenProductIngredients(last).toPlainText());
    }

    /**
     * Dedicated chat workspace with bounded product-specific conversation memory.
     * Neither prompts nor replies are stored in the saved-product repository.
     */
    private void openProductChat(Stage owner) {
        if (last == null) {
            Alert notice = new Alert(Alert.AlertType.INFORMATION,
                    "Analyze or reopen a product before starting a product chat.");
            styleDialog(notice);
            notice.showAndWait();
            return;
        }
        if (chatStage != null && chatStage.isShowing() && chatAnalysis == last) {
            chatStage.toFront();
            chatStage.requestFocus();
            return;
        }
        if (chatStage != null) chatStage.close();
        chatAnalysis = last;
        controller.selectChatProduct(chatAnalysis);
        ProductAnalysis active = chatAnalysis;

        Stage window = new Stage();
        chatStage = window;
        window.initOwner(owner);
        window.initModality(Modality.NONE);
        window.setTitle("NutriLens · Product Chat");
        window.setMinWidth(570);
        window.setMinHeight(610);
        var iconUrl = getClass().getResource("/ca/yorku/nutrilens/ui/nutrilens-logo-128.png");
        if (iconUrl != null) window.getIcons().add(new Image(iconUrl.toExternalForm()));

        Label title = new Label("Ask better questions.");
        title.getStyleClass().add("chat-title");
        Label subtitle = mutedNote("Product: " + active.product().name()
                + " · Previous exchanges retained only in this session");
        subtitle.setWrapText(true);
        VBox heading = new VBox(8, new Label("NUTRILENS  /  CONTEXTUAL AI"), title, subtitle);
        heading.getStyleClass().add("chat-heading");
        ImageView mark = brandLogo(64);
        HBox chatHeader = new HBox(16, mark, heading);
        chatHeader.setAlignment(Pos.CENTER_LEFT);
        chatHeader.getStyleClass().add("chat-header");

        VBox messages = new VBox(14);
        messages.getStyleClass().add("chat-messages");
        for (var turn : controller.productChatHistory()) {
            messages.getChildren().add(chatBubble("YOU", turn.question(), true));
            messages.getChildren().add(chatBubble("NUTRILENS", turn.answer(), false));
        }
        if (messages.getChildren().isEmpty()) {
            messages.getChildren().add(chatBubble("NUTRILENS",
                    "I can answer follow-up questions about the label values and explain "
                    + "what is known or unknown. Responses require OpenAI API access.", false));
        }
        ScrollPane scroll = new ScrollPane(messages);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("chat-scroll");
        VBox.setVgrow(scroll, javafx.scene.layout.Priority.ALWAYS);

        TextArea question = new TextArea();
        question.setWrapText(true);
        question.setPromptText("Ask a question about this product…");
        question.setPrefRowCount(2);
        question.setMaxHeight(105);
        question.getStyleClass().add("chat-composer-input");
        Button send = new Button("Send  ↗");
        send.getStyleClass().add("chat-send");
        Button clear = new Button("New conversation");
        clear.getStyleClass().add("chat-reset");
        Label status = mutedNote("AI responses are educational; review sources independently.");
        status.getStyleClass().add("chat-status");
        status.setWrapText(true);

        Runnable submit = () -> {
            String text = question.getText().strip();
            if (text.isBlank()) return;
            if (text.length() > 500) {
                status.setText("Question must be 500 characters or fewer.");
                return;
            }
            send.setDisable(true);
            clear.setDisable(true);
            question.setDisable(true);
            status.setText("Thinking… (live OpenAI request)");
            Task<String> task = new Task<>() {
                @Override protected String call() throws Exception {
                    return controller.chatAboutProduct(active, text);
                }
            };
            task.setOnSucceeded(event -> {
                send.setDisable(false);
                clear.setDisable(false);
                question.setDisable(false);
                if (!window.isShowing()) return;
                messages.getChildren().add(chatBubble("YOU", text, true));
                messages.getChildren().add(chatBubble("NUTRILENS", task.getValue(), false));
                question.clear();
                status.setText("Conversation retained for this product only · Last six exchanges");
                scroll.setVvalue(1.0);
                question.requestFocus();
            });
            task.setOnFailed(event -> {
                send.setDisable(false);
                clear.setDisable(false);
                question.setDisable(false);
                if (!window.isShowing()) return;
                Throwable cause = task.getException();
                status.setText("AI unavailable: " + (cause == null
                        ? "Unknown error" : cause.getMessage()));
                // A failed request does not enter the conversation history.
            });
            Thread worker = new Thread(task, "nutrilens-product-chat");
            worker.setDaemon(true);
            worker.start();
        };
        send.setOnAction(event -> submit.run());
        question.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER && !event.isShiftDown()) {
                event.consume();
                submit.run();
            }
        });
        clear.setOnAction(event -> {
            controller.resetProductChat();
            controller.selectChatProduct(active);
            messages.getChildren().clear();
            messages.getChildren().add(chatBubble("NUTRILENS",
                    "New conversation started. What would you like to know?", false));
            status.setText("Conversation cleared from memory.");
        });
        HBox composer = new HBox(12, question, send);
        HBox.setHgrow(question, javafx.scene.layout.Priority.ALWAYS);
        composer.setAlignment(Pos.CENTER);
        composer.getStyleClass().add("chat-composer");
        VBox footer = new VBox(9, composer, new HBox(12, clear, status),
                mutedNote("Enter to send · Shift+Enter for a new line · Avoid private information"));
        footer.getStyleClass().add("chat-footer");
        javafx.scene.layout.BorderPane content = new javafx.scene.layout.BorderPane();
        content.setTop(chatHeader);
        content.setCenter(scroll);
        content.setBottom(footer);
        content.getStyleClass().addAll("app-shell", "chat-shell");
        if (uiPreferences.getBoolean("auroraDarkTheme", true)) {
            content.getStyleClass().add("dark");
        }
        Scene scene = new Scene(content, 700, 760);
        var stylesheet = getClass().getResource("/ca/yorku/nutrilens/ui/nutrilens.css");
        if (stylesheet != null) scene.getStylesheets().add(stylesheet.toExternalForm());
        window.setScene(scene);
        window.setOnHidden(event -> { if (chatStage == window) chatStage = null; });
        window.show();
        question.requestFocus();
    }

    private VBox chatBubble(String role, String message, boolean user) {
        Label speaker = new Label(role);
        speaker.getStyleClass().add("chat-speaker");
        Label text = new Label(message);
        text.setWrapText(true);
        text.getStyleClass().add("chat-bubble-text");
        VBox bubble = new VBox(6, speaker, text);
        bubble.getStyleClass().addAll("chat-bubble", user ? "chat-user" : "chat-assistant");
        bubble.setMaxWidth(580);
        return bubble;
    }

    private void explainIngredientWithAI(Button button) {
        TextInputDialog dialog = new TextInputDialog();
        styleDialog(dialog);
        dialog.setTitle("NutriLens AI — Ingredient Explanation");
        dialog.setHeaderText("Explain a packaged-food ingredient");
        dialog.setContentText("Ingredient name:");
        dialog.showAndWait().map(String::strip).filter(s -> !s.isBlank())
                .ifPresent(ingredient -> runAiTask(button,
                        "Ingredient: " + ingredient,
                        () -> controller.explainIngredient(ingredient)));
    }

    private void askAboutProductWithAI(Button button) {
        if (last == null) {
            new Alert(Alert.AlertType.INFORMATION,
                    "Analyze or reopen a product before asking about it.").showAndWait();
            return;
        }
        // Capture this analysis so a later scan doesn't change the AI context mid-request.
        ProductAnalysis analysis = last;
        TextInputDialog dialog = new TextInputDialog();
        styleDialog(dialog);
        dialog.setTitle("NutriLens AI — Product Questions");
        dialog.setHeaderText("Question about: " + analysis.product().name());
        dialog.setContentText("Your question (sends label data to the configured AI provider):");
        dialog.showAndWait().map(String::strip).filter(s -> !s.isBlank())
                .ifPresent(question -> runAiTask(button,
                        "Product question: " + question,
                        () -> controller.askAboutProduct(analysis, question)));
    }

    private void runAiTask(Button button, String heading,
            java.util.concurrent.Callable<String> work) {
        button.setDisable(true);
        output.appendText("\nAI request in progress: " + heading + "\n");
        Task<String> task = new Task<>() {
            @Override
            protected String call() throws Exception {
                return work.call();
            }
        };
        task.setOnSucceeded(event -> {
            button.setDisable(false);
            output.appendText("\n--- AI EXPLANATION ---\n"
                    + task.getValue() + "\n"
                    + "[Model-generated explanation; external evidence not verified.]\n");
        });
        task.setOnFailed(event -> {
            button.setDisable(false);
            Throwable failure = task.getException();
            output.appendText("\nAI unavailable: "
                    + (failure == null ? "Unknown error" : failure.getMessage()) + "\n");
        });
        Thread thread = new Thread(task, "nutrilens-ai-request");
        thread.setDaemon(true);
        thread.start();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
