import javafx.application.Application;
import javafx.geometry.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

// Main menu that provides access to sub-menu utilities.
// CODED BY: Jacob Lesher
public class Main extends Application 
{

    private BorderPane mainLayout;
    private GridPane dashboard;
    private VBox menuContent;
    private HBox header;

    /****************************************************************************/
    /* Function name: start                                                     */
    /* Description:   Sets up and displays the main application window          */
    /*                and dashboard                                             */
    /* Parameters:    Stage primaryStage – the main application window          */
    /* Return Value:  void – launches the main application interface            */
    /****************************************************************************/
    @Override
    public void start(Stage primaryStage) 
    {

        // Creates the main application layout.
        mainLayout = new BorderPane();
        mainLayout.setPadding(new Insets(28, 35, 25, 35));

        // Creates the studio logo and name displayed in every scene.
        Image logoImage = new Image(getClass().getResourceAsStream("/Images/FISlogo.png"));
        ImageView logo = new ImageView(logoImage);
        logo.setFitWidth(45);
        logo.setFitHeight(45);
        logo.setPreserveRatio(true);

        Label studioName = new Label("Fully Imagined Studios");
        studioName.getStyleClass().add("studio-name");

        // Creates a spacer to move the Back button to right side of the header.
        Region spacer = new Region();
        HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);

        header = new HBox(15, logo, studioName, spacer);
        header.getStyleClass().add("header");
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(10));

        // Creates dashboard layout and populates it with "cards" that serve as menu options.
        dashboard = new GridPane();
        dashboard.setAlignment(Pos.CENTER);
        dashboard.setHgap(75);
        dashboard.setVgap(35);
        dashboard.setPadding(new Insets(30, 0, 0, 0));

        // First row of options.
        dashboard.add(createDashboardCard("Clients", "Add, edit, delete, and search records", "/Images/Clients.png"), 0, 0);
        dashboard.add(createDashboardCard("Appointments", "Manage inquiries and appointments", "/Images/Appointments.png"), 1, 0);
        dashboard.add(createDashboardCard("Jobs", "Create and manage photography jobs", "/Images/Jobs.png"), 2, 0);

        // Second row of options.
        dashboard.add(createDashboardCard("Contracts", "Create and manage contracts", "/Images/Contracts.png"), 0, 1);
        dashboard.add(createDashboardCard("Payments & Orders", "Track payments, proofs, and orders", "/Images/Payments.png"), 1, 1);
        dashboard.add(createDashboardCard("Reports", "View schedules, A/R, and client reports", "/Images/Reports.png"), 2, 1);
        
        // Welcome message.
        Label welcomeTitle = new Label("Welcome to Fully Imagined Studios!");
        welcomeTitle.getStyleClass().add("welcome-title");

        Label welcomeDescription = new Label("Select an option below to get started!");
        welcomeDescription.getStyleClass().add("welcome-description");

        // Create a VBox to organize the welcome message.
        VBox welcomeSection = new VBox(10);
        welcomeSection.setAlignment(Pos.CENTER);
        welcomeSection.setPadding(new Insets(0, 0, 40, 0));
        welcomeSection.getChildren().addAll(welcomeTitle, welcomeDescription);

        // Combines the welcome message and dashboard cards.
        menuContent = new VBox(20);
        menuContent.setAlignment(Pos.CENTER);
        menuContent.getChildren().addAll(welcomeSection, dashboard);

        // Combines header and menu content to create the main menu display.
        mainLayout.setTop(header);
        mainLayout.setCenter(menuContent);

        Scene scene = new Scene(mainLayout, 1200, 800);

        scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());

        primaryStage.setTitle("Fully Imagined Studios");
        primaryStage.setScene(scene);
        primaryStage.setResizable(true);
        primaryStage.show();
    }

    /***************************************************************************/
    /* Function name: showDashboard                                            */
    /* Description:   Returns the application to the main dashboard            */
    /* Parameters:    None                                                     */
    /* Return Value:  void – displays the main dashboard and removes the       */
    /* 						Back button                                        */
    /***************************************************************************/
    public void showDashboard()
    {
    	mainLayout.setCenter(menuContent);

        // Checks for the Back button in the header.
        if (header.getChildren().size() > 3) 
        {
        	// Removes the Back button from the header.
            header.getChildren().remove(3);
        }
    }

    /***************************************************************************/
    /* Function name: showBackButton                                           */
    /* Description:   Adds the Back button to the application header           */
    /* Parameters:    None                                                     */
    /* Return Value:  void – displays the Back button in the header            */
    /***************************************************************************/
    public void showBackButton() 
    {
    	// Checks if the Back button has not already been added.
        if (header.getChildren().size() == 3)
        {
        	// Creates and adds the Back button to the header.
            Button backButton = new Button("Back");
            backButton.getStyleClass().add("logout-button");

            backButton.setOnAction(event -> showDashboard());

            header.getChildren().add(backButton);
        }
    }

    /***************************************************************************/
    /* Function name: createDashboardCard                                      */
    /* Description:   Creates a dashboard card with a title, description       */
    /*                and image                                                */
    /* Parameters:    String title – the name of the dashboard section         */
    /*                String description – a brief description of the          */
    /* 									   dashboard section                   */
    /*                String imagePath – the path to the image displayed on    */
    /*                                   the card                              */
    /* Return Value:  VBox – the dashboard card containing the section button  */
    /***************************************************************************/
    private VBox createDashboardCard(String title, String description, String imagePath)
    {
    	// Creates card heading and populates it with respective information.
        Label heading = new Label(title);
        heading.getStyleClass().add("card-heading");
        heading.setAlignment(Pos.CENTER);

        // Creates card description and populates it with respective information.
        Label descriptionLabel = new Label(description);
        descriptionLabel.getStyleClass().add("card-description");
        descriptionLabel.setAlignment(Pos.CENTER);
        descriptionLabel.setWrapText(true);
        
        // Loads the image associated with the dashboard card.
        Image iconImage = new Image(getClass().getResourceAsStream(imagePath));
        ImageView icon = new ImageView(iconImage);
        icon.setFitWidth(40);
        icon.setFitHeight(40);
        icon.setPreserveRatio(true);

        // Combines the description and image together.
        VBox cardContent = new VBox(10);
        cardContent.setAlignment(Pos.CENTER);
        cardContent.getChildren().addAll(descriptionLabel, icon);

        // Creates click-able dashboard button.
        Button cardButton = new Button();
        cardButton.setGraphic(cardContent);
        cardButton.setPrefSize(120, 120);
        cardButton.getStyleClass().add("dashboard-button");

        // Determines which scene to open when a dashboard button is clicked.
        cardButton.setOnAction(event -> 
        {

            if (title.equals("Clients")) 
            {
                // Open Clients scene.
                Clients.showClients(mainLayout, this);
            }
            else if (title.equals("Appointments")) 
            {
                // Open Appointments scene.
                Appointments.showAppointments(mainLayout, this);
            }
            else if (title.equals("Jobs"))
            {
            	// Open Jobs scene.
                Jobs.showJobs(mainLayout, this);
            }
            else
            {
            	// Message for sections not developed... to be deleted once all scenes are complete.
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle(title);
                alert.setHeaderText(title);
                alert.setContentText("This section will be developed next.");
                alert.showAndWait();
            }
        });

        // Combines the heading and button to create a completed card.
        VBox card = new VBox(10);
        card.setAlignment(Pos.CENTER);
        card.getChildren().addAll(heading, cardButton);

        return card;
    }

    /***************************************************************************/
    /* Function name: main                                                     */
    /* Description:   Launches the JavaFX application                          */
    /* Parameters:    String[] args – command-line arguments                   */
    /* Return Value:  void – starts the application                            */
    /***************************************************************************/
    public static void main(String[] args) {
        launch(args);
    }
}
