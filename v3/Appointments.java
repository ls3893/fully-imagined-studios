import javafx.geometry.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.collections.*;
import javafx.beans.property.ReadOnlyStringWrapper;
import java.sql.*;

// Sub-menu to view, add, edit, delete, and schedule appointments.
// CODED BY: Jacob Lesher
public class Appointments 
{
    /***************************************************************************/
    /* Function name: showAppointments                                         */
    /* Description:   Displays the Appointments scene and appointment          */
    /*                management table                                         */
    /* Parameters:    BorderPane mainLayout – the main application layout      */
    /* 				  Main main - the main application window                  */
    /* Return Value:  void – displays the Appointments scene                   */
    /***************************************************************************/
    public static void showAppointments(BorderPane mainLayout, Main main) 
    {
        Label appointmentsTitle = new Label("Appointments");
        appointmentsTitle.getStyleClass().add("clients-title");

        // Appointment records table.
        TableView<String[]> appointmentTable = new TableView<>();
        TableColumn<String[], String> idColumn = new TableColumn<>("Appointment ID");
        TableColumn<String[], String> dateColumn = new TableColumn<>("Date");
        TableColumn<String[], String> timeColumn = new TableColumn<>("Time");
        TableColumn<String[], String> staffColumn = new TableColumn<>("Assigned Staff");
        TableColumn<String[], String> clientColumn = new TableColumn<>("Client");

        // Connect table columns to appointment data.
        idColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[0]));
        dateColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[1]));
        timeColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[2]));
        staffColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[3]));
        clientColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[4]));
        appointmentTable.getColumns().add(idColumn);
        appointmentTable.getColumns().add(dateColumn);
        appointmentTable.getColumns().add(timeColumn);
        appointmentTable.getColumns().add(staffColumn);
        appointmentTable.getColumns().add(clientColumn);
        appointmentTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        appointmentTable.setPrefHeight(220);

        // Retrieve appointments from database.
        ObservableList<String[]> appointments = FXCollections.observableArrayList();

        try 
        {
        	// Connect to the DB and retrieve appointment information with staff and client names.
            Connection connection = connect();
            Statement statement = connection.createStatement();
            ResultSet results = statement.executeQuery
            (
                "SELECT A.AppointmentID, " + "TO_CHAR(A.APPDate, 'YYYY-MM-DD'), " + "A.APPTime, " + "S.STAFirstName || ' ' || S.STALastName, " + 
                "C.CLIFirstName || ' ' || C.CLILastName, " + "A.StaffID, A.InquiryID " +
                "FROM APPOINTMENT A " +
                "JOIN STAFF S ON A.StaffID = S.StaffID " + "JOIN INQUIRY I ON A.InquiryID = I.InquiryID " + "JOIN CLIENT C ON I.ClientID = C.ClientID " +
                "ORDER BY A.AppointmentID"
            );

            // Go through each appointment record returned by the query.
            while (results.next()) 
            {
            	// Store the current appointment information in a String array.
                String[] appointment = 
               {
                    results.getString(1),
                    results.getString(2),
                    results.getString(3),
                    results.getString(4),
                    results.getString(5),
                    results.getString(6),
                    results.getString(7)
                };

                appointments.add(appointment);
            }

            appointmentTable.setItems(appointments);

            results.close();
            statement.close();
            connection.close();

        }
        catch (Exception e) 
        {
            e.printStackTrace();
        }

        // Add Appointment button.
        Button addAppointmentButton = new Button("Add Appointment");
        addAppointmentButton.getStyleClass().add("add-button");
        addAppointmentButton.setOnAction(event -> showAppointmentForm(mainLayout, main, null, null));

        // Edit Appointment button.
        Button editAppointmentButton = new Button("Edit Appointment");
        editAppointmentButton.getStyleClass().add("add-button");
        editAppointmentButton.setOnAction(event -> 
        {
        	// Get the appointment currently selected in the table.
            String[] selectedAppointment = appointmentTable.getSelectionModel().getSelectedItem();

            // Check whether an appointment was selected.
            if (selectedAppointment == null)
            {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("No Appointment Selected");
                alert.setHeaderText("Select an Appointment");
                alert.setContentText("Please select an appointment from the table first.");
                alert.showAndWait();

                return;
            }

            showAppointmentForm(mainLayout, main, selectedAppointment, null);
        });

        // Delete Appointment button.
        Button deleteAppointmentButton = new Button("Delete Appointment");
        deleteAppointmentButton.getStyleClass().add("add-button");
        deleteAppointmentButton.setOnAction(event -> 
        {
        	// Get the appointment currently selected in the table.
            String[] selectedAppointment = appointmentTable.getSelectionModel().getSelectedItem();

            // Check whether an appointment was selected.
            if (selectedAppointment == null) 
            {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("No Appointment Selected");
                alert.setHeaderText("Select an Appointment");
                alert.setContentText("Please select an appointment from the table first.");
                alert.showAndWait();

                return;
            }

            // Ask the user to confirm the deletion.
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Delete Appointment");
            confirm.setHeaderText("Delete Appointment " + selectedAppointment[0] + "?");
            confirm.setContentText("Are you sure you want to delete this appointment?");

            java.util.Optional<ButtonType> result = confirm.showAndWait();

            // Only continue if the user confirms the deletion.
            if (result.isPresent() && result.get() == ButtonType.OK) 
            {
                try 
                {
                	// Connect to the DB and delete the selected appointment.
                    Connection connection = connect();
                    String sql = "DELETE FROM APPOINTMENT WHERE AppointmentID = ?";
                    PreparedStatement delete = connection.prepareStatement(sql);
                    delete.setInt(1, Integer.parseInt(selectedAppointment[0]));
                    delete.executeUpdate();
                    delete.close();
                    connection.close();

                    showAppointments(mainLayout, main);
                } 
                catch (Exception e) 
                {
                	// Display an error if the appointment could not be deleted.
                    e.printStackTrace();
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Database Error");
                    alert.setHeaderText("Unable to Delete Appointment");
                    alert.setContentText(e.getMessage());
                    alert.showAndWait();
                }
            }
        });

        // Create an HBox to hold the appointment management buttons.
        HBox appointmentManagement = new HBox(15);
        appointmentManagement.setAlignment(Pos.CENTER_LEFT);
        appointmentManagement.getChildren().addAll(addAppointmentButton, editAppointmentButton, deleteAppointmentButton);

        // Create a title for the Incoming Inquiries section.
        Label inquiriesTitle = new Label("Incoming Inquiries");
        inquiriesTitle.getStyleClass().add("clients-title");

        // Create columns for each piece of inquiry information.
        TableView<String[]> inquiryTable = new TableView<>();
        TableColumn<String[], String> inquiryIDColumn = new TableColumn<>("Inquiry ID");
        TableColumn<String[], String> receivedColumn = new TableColumn<>("Date Received");
        TableColumn<String[], String> inquiryClientColumn = new TableColumn<>("Client");
        TableColumn<String[], String> serviceColumn = new TableColumn<>("Service Type");
        TableColumn<String[], String> requestedDateColumn = new TableColumn<>("Requested Date");
        TableColumn<String[], String> locationColumn = new TableColumn<>("Location");

        // Tell each column which position in the inquiry array contains its value.
        inquiryIDColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[0]));
        receivedColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[1]));
        inquiryClientColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[2]));
        serviceColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[3]));
        requestedDateColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[4]));
        locationColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[5]));

        // Add the columns to the incoming inquiries table.
        inquiryTable.getColumns().add(inquiryIDColumn);
        inquiryTable.getColumns().add(receivedColumn);
        inquiryTable.getColumns().add(inquiryClientColumn);
        inquiryTable.getColumns().add(serviceColumn);
        inquiryTable.getColumns().add(requestedDateColumn);
        inquiryTable.getColumns().add(locationColumn);
        inquiryTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        inquiryTable.setPrefHeight(220);

        // Retrieve inquiries that do not have appointments.
        ObservableList<String[]> inquiries = FXCollections.observableArrayList();

        try 
        {
            // Connect to DB and retrieve inquiries that do not have a scheduled appointment.
        	Connection connection = connect();
            Statement statement = connection.createStatement();
            ResultSet results = statement.executeQuery(
                "SELECT I.InquiryID, " + "TO_CHAR(I.INQDate, 'YYYY-MM-DD'), " + "C.CLIFirstName || ' ' || C.CLILastName, " + "I.INQRequestedServiceType, " +
                "TO_CHAR(I.INQRequestedDate, 'YYYY-MM-DD'), " + "I.INQRequestedLocation, " + "I.INQStartTime " +
                "FROM INQUIRY I " +
                "JOIN CLIENT C ON I.ClientID = C.ClientID " +
                "WHERE NOT EXISTS (" + "SELECT 1 FROM APPOINTMENT A " + "WHERE A.InquiryID = I.InquiryID) " +
                "ORDER BY I.InquiryID"
            );

            // Go through each inquiry record returned by the query.
            while (results.next())
            {
            	// Store the current inquiry information in a String array.
                String[] inquiry = 
                {
                    results.getString(1),
                    results.getString(2),
                    results.getString(3),
                    results.getString(4),
                    results.getString(5),
                    results.getString(6),
                    results.getString(7)
                };

                inquiries.add(inquiry);
            }

            inquiryTable.setItems(inquiries);

            results.close();
            statement.close();
            connection.close();

        }
        catch (Exception e) 
        {
            e.printStackTrace();
        }

        // Schedule Appointment button.
        Button scheduleAppointmentButton = new Button("Schedule Appointment");
        scheduleAppointmentButton.getStyleClass().add("add-button");
        scheduleAppointmentButton.setOnAction(event -> 
        {
        	// Get the inquiry currently selected in the table.
            String[] selectedInquiry = inquiryTable.getSelectionModel().getSelectedItem();

            // Check whether an inquiry was selected.
            if (selectedInquiry == null)
            {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("No Inquiry Selected");
                alert.setHeaderText("Select an Inquiry");
                alert.setContentText("Please select an inquiry from the table first.");
                alert.showAndWait();

                return;
            }

            showAppointmentForm(mainLayout, main, null, selectedInquiry);
        });

        // Create an HBox to hold the inquiry management buttons.
        HBox inquiryManagement = new HBox(15);
        inquiryManagement.setAlignment(Pos.CENTER_LEFT);
        inquiryManagement.getChildren().add(scheduleAppointmentButton);

        // Create a VBox to organize the appointment and inquiry sections.
        VBox appointmentsLayout = new VBox(15);
        appointmentsLayout.setAlignment(Pos.TOP_LEFT);
        appointmentsLayout.setPadding(new Insets(30));
        appointmentsLayout.getChildren().addAll(appointmentsTitle, appointmentTable, appointmentManagement, inquiriesTitle, inquiryTable, inquiryManagement);

        // Place the Appointments layout inside a ScrollPane.
        ScrollPane scrollPane = new ScrollPane(appointmentsLayout);
        scrollPane.setFitToWidth(true);

        mainLayout.setCenter(scrollPane);
        main.showBackButton();
    }

    /*****************************************************************************/
    /* Function name: showAppointmentForm                                        */
    /* Description:   Displays the form to add, edit, or schedule an appointment */
    /* Parameters:    BorderPane mainLayout – the main application layout        */
    /* 				  Main main – the main application window                    */
    /* 				  String[] appointment – the existing appointment            */ 
    /*                                       information being edited            */
    /* 				  String[] inquiry – the selected inquiry information when   */
    /* 									 scheduling an appointment               */
    /* Return Value: void – displays and processes the appointment form          */
    /*****************************************************************************/
    private static void showAppointmentForm(BorderPane mainLayout, Main main, String[] appointment, String[] inquiry) 
    {
    	// Check whether an existing appointment is being edited.
        boolean editing = appointment != null;

        Dialog<ButtonType> dialog = new Dialog<>();

        // Set the dialog title and header based on whether an appointment is being edited or added.
        if (editing) 
        {
            dialog.setTitle("Edit Appointment");
            dialog.setHeaderText("Update Appointment Information");
        } 
        else
        {
            dialog.setTitle("Add Appointment");
            dialog.setHeaderText("Enter Appointment Information");
        }

        ButtonType saveButton = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButton, ButtonType.CANCEL);

        // Create fields for entering the appointment information.
        TextField dateField = new TextField();
        TextField timeField = new TextField();
        TextField staffField = new TextField();
        TextField inquiryField = new TextField();
        // Set example text to show the expected format for each field.
        dateField.setPromptText("YYYY-MM-DD");
        timeField.setPromptText("Example: 10:00");
        staffField.setPromptText("Enter Staff ID");
        inquiryField.setPromptText("Enter Inquiry ID");

        // Fill in existing information when editing.
        if (editing) 
        {
        	// Fill in the fields using the selected appointment's information
            dateField.setText(appointment[1]);
            timeField.setText(appointment[2]);
            staffField.setText(appointment[5]);
            inquiryField.setText(appointment[6]);
        }

        // Fill in inquiry information when scheduling from an inquiry.
        else if (inquiry != null) 
        {
        	// Use the selected inquiry's requested date, time, and ID.
            dateField.setText(inquiry[4]);
            timeField.setText(inquiry[6]);
            inquiryField.setText(inquiry[0]);
        }

        // Add each label and its corresponding input field to the form.
        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(20));
        form.add(new Label("Appointment Date:"), 0, 0);
        form.add(dateField, 1, 0);
        form.add(new Label("Appointment Time:"), 0, 1);
        form.add(timeField, 1, 1);
        form.add(new Label("Staff ID:"), 0, 2);
        form.add(staffField, 1, 2);
        form.add(new Label("Inquiry ID:"), 0, 3);
        form.add(inquiryField, 1, 3);

        dialog.getDialogPane().setContent(form);

        java.util.Optional<ButtonType> result = dialog.showAndWait();

        // Check that all required fields contain information.
        if (result.isPresent() && result.get() == saveButton) 
        {
            if (dateField.getText().trim().isEmpty() ||
                timeField.getText().trim().isEmpty() ||
                staffField.getText().trim().isEmpty() ||
                inquiryField.getText().trim().isEmpty()) 
            {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Missing Information");
                alert.setHeaderText("Incomplete Appointment Information");
                alert.setContentText("Please fill in all fields.");
                alert.showAndWait();

                return;
            }

            try
            {
                // Validate the date and ID fields.
                java.sql.Date.valueOf(dateField.getText().trim());

                int staffID = Integer.parseInt(staffField.getText().trim());
                int inquiryID = Integer.parseInt(inquiryField.getText().trim());

                // Connect to the DB.
                Connection connection = connect();

                // Update the existing appointment if editing.
                if (editing) 
                {
                	// Update the selected appointment's information.
                    String sql = "UPDATE APPOINTMENT SET APPDate = TO_DATE(?, 'YYYY-MM-DD'), " + "APPTime = ?, StaffID = ?, InquiryID = ? " +
                                 "WHERE AppointmentID = ?";

                    PreparedStatement update = connection.prepareStatement(sql);

                    // Set the SQL parameters using the updated appointment information.
                    update.setString(1, dateField.getText().trim());
                    update.setString(2, timeField.getText().trim());
                    update.setInt(3, staffID);
                    update.setInt(4, inquiryID);
                    update.setInt(5, Integer.parseInt(appointment[0]));
                    update.executeUpdate();
                    update.close();

                } 
                else 
                {
                    // Generate the next Appointment ID.
                    Statement statement = connection.createStatement();
                    ResultSet results = statement.executeQuery("SELECT NVL(MAX(AppointmentID), 0) + 1 FROM APPOINTMENT");
                    results.next();
                    int nextID = results.getInt(1);
                    results.close();
                    statement.close();

                    // Create a SQL statement to insert the appointment information.
                    String sql = "INSERT INTO APPOINTMENT " +
                                 "(AppointmentID, APPDate, APPTime, StaffID, InquiryID) " +
                                 "VALUES (?, TO_DATE(?, 'YYYY-MM-DD'), ?, ?, ?)";

                    PreparedStatement insert = connection.prepareStatement(sql);

                    // Set the SQL parameters using the new appointment information.
                    insert.setInt(1, nextID);
                    insert.setString(2, dateField.getText().trim());
                    insert.setString(3, timeField.getText().trim());
                    insert.setInt(4, staffID);
                    insert.setInt(5, inquiryID);
                    insert.executeUpdate();
                    insert.close();
                }

                connection.close();

                showAppointments(mainLayout, main);

            } 
            catch (Exception e) 
            {
            	// Display an error if the appointment could not be saved.
                e.printStackTrace();
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Database Error");
                alert.setHeaderText("Unable to Save Appointment");
                alert.setContentText("Check that the date is YYYY-MM-DD and that the Staff ID and Inquiry ID exist." +  e.getMessage());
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
