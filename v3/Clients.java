import javafx.geometry.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.collections.*;
import javafx.beans.property.ReadOnlyStringWrapper;
import java.sql.*;

// Sub-menu to view, delete, add, and edit clients.
// CODED BY: Jacob Lesher
public class Clients 
{
    /***************************************************************************/
    /* Function name: showClients                                              */
    /* Description:   Displays the Clients scene and client management table   */
    /* Parameters:    BorderPane mainLayout – the main application layout      */
    /* 			      Main main – the main application window                  */
    /* Return Value:  void – displays the Clients scene                        */
    /***************************************************************************/
    public static void showClients(BorderPane mainLayout, Main main) 
    {
        Label clientsTitle = new Label("Clients");
        clientsTitle.getStyleClass().add("clients-title");

        Button addClientButton = new Button("Add Client");
        addClientButton.setOnAction(event -> showAddClientForm(mainLayout, main));
        addClientButton.getStyleClass().add("add-button");

        // Client records table.
        TableView<String[]> clientTable = new TableView<>();
        TableColumn<String[], String> idColumn = new TableColumn<>("Client ID");
        TableColumn<String[], String> typeColumn = new TableColumn<>("Type");
        TableColumn<String[], String> firstNameColumn = new TableColumn<>("First Name");
        TableColumn<String[], String> lastNameColumn = new TableColumn<>("Last Name");
        TableColumn<String[], String> companyColumn = new TableColumn<>("Company");
        TableColumn<String[], String> phoneColumn = new TableColumn<>("Phone");
        TableColumn<String[], String> emailColumn = new TableColumn<>("Email");

        // Connect table columns to client data.
        idColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[0]));
        typeColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[1]));
        firstNameColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[2]));
        lastNameColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[3]));
        companyColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[4]));
        phoneColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[5]));
        emailColumn.setCellValueFactory(data ->new ReadOnlyStringWrapper(data.getValue()[6]));

        // Add the columns to the client table.
        clientTable.getColumns().add(idColumn);
        clientTable.getColumns().add(typeColumn);
        clientTable.getColumns().add(firstNameColumn);
        clientTable.getColumns().add(lastNameColumn);
        clientTable.getColumns().add(companyColumn);
        clientTable.getColumns().add(phoneColumn);
        clientTable.getColumns().add(emailColumn);
        clientTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        // Retrieve clients from database.
        ObservableList<String[]> clients = FXCollections.observableArrayList();

        try 
        {
        	// Connect to the DB and retrieve all records from CLIENT.
            Connection connection = connect();
            Statement statement = connection.createStatement();
            ResultSet results = statement.executeQuery("SELECT * FROM CLIENT");

            // Go through each client record returned by the query.
            while (results.next())
            {
            	// Store the current client's information in a String array.
                String[] client = 
                {
                    results.getString("ClientID"),
                    results.getString("CLIType"),
                    results.getString("CLIFirstName"),
                    results.getString("CLILastName"),
                    results.getString("CLICompanyName"),
                    results.getString("CLIPhoneNumber"),
                    results.getString("CLIEmailAddress"),
                    results.getString("CLIStreetAddress"),
                    results.getString("CLICity"),
                    results.getString("CLIState"),
                    results.getString("CLIZipCode")
                };

                clients.add(client);
            }

            clientTable.setItems(clients);

            results.close();
            statement.close();
            connection.close();

        } 
        catch (Exception e) 
        { 
            e.printStackTrace();
        }

        // Edit Client button.
        Button editClientButton = new Button("Edit Client");
        editClientButton.getStyleClass().add("add-button");
        editClientButton.setOnAction(event -> 
        {
        	// Get the client currently selected in the table.
            String[] selectedClient = clientTable.getSelectionModel().getSelectedItem();

            // Check whether a client was selected.
            if (selectedClient == null) 
            {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("No Client Selected");
                alert.setHeaderText("Select a Client");
                alert.setContentText("Please select a client from the table first.");
                alert.showAndWait();
                return;
            }

            showEditClientForm(mainLayout, selectedClient, main);
        });

        // Delete Client button.
        Button deleteClientButton = new Button("Delete Client");
        deleteClientButton.getStyleClass().add("add-button");
        deleteClientButton.setOnAction(event -> 
        {
        	// Get the client currently selected in the table.
            String[] selectedClient = clientTable.getSelectionModel().getSelectedItem();

            // Check whether a client was selected.
            if (selectedClient == null) 
            {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("No Client Selected");
                alert.setHeaderText("Select a Client");
                alert.setContentText("Please select a client from the table first.");
                alert.showAndWait();
                return;
            }

            // Ask the user to confirm the deletion.
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Delete Client");
            confirm.setHeaderText("Delete " + selectedClient[2] + " " + selectedClient[3] + "?");
            confirm.setContentText("Are you sure you want to delete this client?");
            java.util.Optional<ButtonType> result = confirm.showAndWait();

            // Only continue if the user confirms the deletion.
            if (result.isPresent() && result.get() == ButtonType.OK) 
            {
                try 
                {
                	// Connect to DB and delete a selected client.
                    Connection connection = connect();
                    String sql = "DELETE FROM CLIENT WHERE ClientID = ?";
                    PreparedStatement delete = connection.prepareStatement(sql);
                    delete.setInt(1, Integer.parseInt(selectedClient[0]));
                    delete.executeUpdate();
                    delete.close();
                    connection.close();

                    showClients(mainLayout, main);

                }
                catch (Exception e) 
                {
                	// Display an error if the client could not be deleted.
                    e.printStackTrace();
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Unable to Delete Client");
                    alert.setHeaderText("Database Error");
                    alert.setContentText("This client may have related records and cannot be deleted.");
                    alert.showAndWait();
                }
            }
        });

        // Create an HBox to hold the client management buttons.
        HBox clientManagement = new HBox(15);
        clientManagement.setAlignment(Pos.CENTER_LEFT);
        clientManagement.getChildren().addAll(addClientButton, editClientButton, deleteClientButton);

        // Main Clients layout.
        VBox clientsLayout = new VBox(20);
        clientsLayout.setAlignment(Pos.TOP_LEFT);
        clientsLayout.setPadding(new Insets(30));
        clientsLayout.getChildren().addAll(clientsTitle, clientTable, clientManagement);
        mainLayout.setCenter(clientsLayout);
        main.showBackButton();
    }


    /***************************************************************************/
    /* Function name: showEditClientForm                                       */
    /* Description:   Displays the form to edit an existing client             */
    /* Parameters:    BorderPane mainLayout – the main application layout      */
    /*                String[] client – the selected client's existing         */
    /*                                  information                            */
    /*                Main main – the main application window                  */
    /* Return Value:  void – displays and processes the Edit Client form       */
    /***************************************************************************/
    private static void showEditClientForm(BorderPane mainLayout, String[] client, Main main) 
    {
    	// Create a dialog window for editing a client.
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Edit Client");
        dialog.setHeaderText("Update Client Information");
        ButtonType saveButton = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButton, ButtonType.CANCEL);

        // Create fields and fill them with the selected client's existing information.
        ComboBox<String> typeBox = new ComboBox<>();
        typeBox.getItems().addAll("Individual", "Corporate");
        typeBox.setValue(client[1]);

        TextField firstNameField = new TextField(client[2]);
        TextField lastNameField = new TextField(client[3]);
        TextField companyField = new TextField(client[4]);
        TextField phoneField = new TextField(client[5]);
        TextField emailField = new TextField(client[6]);
        TextField streetField = new TextField(client[7]);
        TextField cityField = new TextField(client[8]);
        TextField stateField = new TextField(client[9]);
        TextField zipField = new TextField(client[10]);

        // Add each label and its respective input field to a form using a GridPane.
        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(20));
        form.add(new Label("Client Type:"), 0, 0);
        form.add(typeBox, 1, 0);
        form.add(new Label("First Name:"), 0, 1);
        form.add(firstNameField, 1, 1);
        form.add(new Label("Last Name:"), 0, 2);
        form.add(lastNameField, 1, 2);
        form.add(new Label("Company Name:"), 0, 3);
        form.add(companyField, 1, 3);
        form.add(new Label("Phone Number:"), 0, 4);
        form.add(phoneField, 1, 4);
        form.add(new Label("Email Address:"), 0, 5);
        form.add(emailField, 1, 5);
        form.add(new Label("Street Address:"), 0, 6);
        form.add(streetField, 1, 6);
        form.add(new Label("City:"), 0, 7);
        form.add(cityField, 1, 7);
        form.add(new Label("State:"), 0, 8);
        form.add(stateField, 1, 8);
        form.add(new Label("ZIP Code:"), 0, 9);
        form.add(zipField, 1, 9);

        dialog.getDialogPane().setContent(form);

        java.util.Optional<ButtonType> result = dialog.showAndWait();

        // Continue only if the user selected Save.
        if (result.isPresent() && result.get() == saveButton) 
        {
        	// Check that all required fields contain information.
            if (typeBox.getValue() == null ||
                firstNameField.getText().trim().isEmpty() ||
                lastNameField.getText().trim().isEmpty() ||
                companyField.getText().trim().isEmpty() ||
                phoneField.getText().trim().isEmpty() ||
                emailField.getText().trim().isEmpty() ||
                streetField.getText().trim().isEmpty() ||
                cityField.getText().trim().isEmpty() ||
                stateField.getText().trim().isEmpty() ||
                zipField.getText().trim().isEmpty()) 
            {
            	// Display a warning if any fields are empty.
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Missing Information");
                alert.setHeaderText("Incomplete Client Information");
                alert.setContentText("Please fill in all fields.");
                alert.showAndWait();
                return;
            }
            try 
            {
            	// Connect to the DB and update selected client's information,
                Connection connection = connect();
                // Update the selected client
                String sql = "UPDATE CLIENT SET CLIType = ?, CLIFirstName = ?, " + "CLILastName = ?, CLICompanyName = ?, CLIPhoneNumber = ?, " +
                             "CLIEmailAddress = ?, CLIStreetAddress = ?, CLICity = ?, " + "CLIState = ?, CLIZipCode = ? WHERE ClientID = ?";
                PreparedStatement update = connection.prepareStatement(sql);

                // Set the updated client information in the SQL statement.
                update.setString(1, typeBox.getValue());
                update.setString(2, firstNameField.getText().trim());
                update.setString(3, lastNameField.getText().trim());
                update.setString(4, companyField.getText().trim());
                update.setString(5, phoneField.getText().trim());
                update.setString(6, emailField.getText().trim());
                update.setString(7, streetField.getText().trim());
                update.setString(8, cityField.getText().trim());
                update.setString(9, stateField.getText().trim());
                update.setString(10, zipField.getText().trim());
                update.setInt(11, Integer.parseInt(client[0]));
                update.executeUpdate();
                update.close();
                connection.close();

                showClients(mainLayout, main);

            } 
            catch (Exception e) 
            {
            	// Display an error if the client could not be updated.
                e.printStackTrace();
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Database Error");
                alert.setHeaderText("Unable to Update Client");
                alert.setContentText(e.getMessage());
                alert.showAndWait();
            }
        }
    }

    /***************************************************************************/
    /* Function name: showAddClientForm                                        */
    /* Description:   Displays the form to add a new client                    */
    /* Parameters:    BorderPane mainLayout – the main application layout      */
    /* 			      Main main – the main application window                  */
    /* Return Value:  void – displays and processes the Add Client form        */
    /***************************************************************************/
    private static void showAddClientForm(BorderPane mainLayout, Main main) 
    {
    	// Create a dialog window for adding a new client.
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Add Client");
        dialog.setHeaderText("Enter Client Information");
        ButtonType saveButton = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButton, ButtonType.CANCEL);

        // Create empty fields for entering the new client's information.
        TextField firstNameField = new TextField();
        TextField lastNameField = new TextField();
        TextField companyField = new TextField();
        TextField phoneField = new TextField();
        TextField emailField = new TextField();
        TextField streetField = new TextField();
        TextField cityField = new TextField();
        TextField stateField = new TextField();
        TextField zipField = new TextField();
        // Set example text to show the expected format for each field.
        firstNameField.setPromptText("Enter First Name");
        lastNameField.setPromptText("Enter Last Name");
        companyField.setPromptText("Enter Company Name");
        phoneField.setPromptText("Example: XXX-XXX-XXXX");
        emailField.setPromptText("Enter Email Address");
        streetField.setPromptText("Enter Street Address");
        cityField.setPromptText("Enter City");
        stateField.setPromptText("Enter State Abbreviation");
        zipField.setPromptText("Enter ZIP code");
        // Create a ComboBox for selecting the client type.
        ComboBox<String> typeBox = new ComboBox<>();
        typeBox.getItems().addAll("Individual", "Corporate");
        typeBox.setValue("Individual");

        // Add each label and its respective input field to a form using a GridPane.
        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(20));
        form.add(new Label("Client Type:"), 0, 0);
        form.add(typeBox, 1, 0);
        form.add(new Label("First Name:"), 0, 1);
        form.add(firstNameField, 1, 1);
        form.add(new Label("Last Name:"), 0, 2);
        form.add(lastNameField, 1, 2);
        form.add(new Label("Company Name:"), 0, 3);
        form.add(companyField, 1, 3);
        form.add(new Label("Phone Number:"), 0, 4);
        form.add(phoneField, 1, 4);
        form.add(new Label("Email Address:"), 0, 5);
        form.add(emailField, 1, 5);
        form.add(new Label("Street Address:"), 0, 6);
        form.add(streetField, 1, 6);
        form.add(new Label("City:"), 0, 7);
        form.add(cityField, 1, 7);
        form.add(new Label("State:"), 0, 8);
        form.add(stateField, 1, 8);
        form.add(new Label("ZIP Code:"), 0, 9);
        form.add(zipField, 1, 9);

        dialog.getDialogPane().setContent(form);

        java.util.Optional<ButtonType> result = dialog.showAndWait();

        // Continue only if the user selected Save.
        if (result.isPresent() && result.get() == saveButton) 
        {
            // Check that all fields are filled in
            if (firstNameField.getText().trim().isEmpty() ||
                lastNameField.getText().trim().isEmpty() ||
                companyField.getText().trim().isEmpty() ||
                phoneField.getText().trim().isEmpty() ||
                emailField.getText().trim().isEmpty() ||
                streetField.getText().trim().isEmpty() ||
                cityField.getText().trim().isEmpty() ||
                stateField.getText().trim().isEmpty() ||
                zipField.getText().trim().isEmpty()) 
            {
            	// Display a warning if any fields are empty.
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Missing Information");
                alert.setHeaderText("Incomplete Client Information");
                alert.setContentText("Please fill in all fields.");
                alert.showAndWait();

                return;
            }
            try 
            {
            	// Connect to the DB and generate the next Client ID.
                Connection connection = connect();
                Statement statement = connection.createStatement();
                ResultSet results = statement.executeQuery("SELECT NVL(MAX(ClientID), 0) + 1 FROM CLIENT");
                results.next();
                int nextID = results.getInt(1);
                results.close();
                statement.close();

                // Create a SQL statement to insert the new client.
                String sql = "INSERT INTO CLIENT VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                PreparedStatement insert = connection.prepareStatement(sql);

                // Set the Client ID and client information in the SQL statement.
                insert.setInt(1, nextID);
                insert.setString(2, typeBox.getValue());
                insert.setString(3, firstNameField.getText().trim());
                insert.setString(4, lastNameField.getText().trim());
                insert.setString(5, companyField.getText().trim());
                insert.setString(6, phoneField.getText().trim());
                insert.setString(7, emailField.getText().trim());
                insert.setString(8, streetField.getText().trim());
                insert.setString(9, cityField.getText().trim());
                insert.setString(10, stateField.getText().trim());
                insert.setString(11, zipField.getText().trim());
                insert.executeUpdate();
                insert.close();
                connection.close();

                showClients(mainLayout, main);

            } 
            catch (Exception e) 
            {
            	// Display an error if the client could not be added.
                e.printStackTrace();
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Database Error");
                alert.setHeaderText("Unable to Add Client");
                alert.setContentText(e.getMessage());
                alert.showAndWait();
            }
        }
    }

    /***************************************************************************/
    /* Function name: connect                                                  */
    /* Description:   Establishes a connection to the Oracle database          */
    /* Parameters:    None                                                     */
    /* Return Value:  Connection – a connection to the Oracle database         */
    /***************************************************************************/
    private static Connection connect() throws ClassNotFoundException, SQLException 
    {
        String url = "jdbc:oracle:thin:@localhost:1521:xe";
        String user = "DBADMIN";
        String password = "DBADMIN";

        Class.forName("oracle.jdbc.driver.OracleDriver");

        Connection connection = DriverManager.getConnection(url, user, password);

        System.out.println("Connection Success");

        return connection;
    }
}
