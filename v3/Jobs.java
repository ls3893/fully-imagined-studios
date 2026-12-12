import javafx.geometry.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.collections.*;
import javafx.beans.property.ReadOnlyStringWrapper;
import java.sql.*;

// Sub-menu to view, edit, delete, and assign staff to jobs.
// CODED BY: Jacob Lesher
public class Jobs 
{
    /****************************************************************************/
    /* Function name: showJobs                                                  */
    /* Description:   Displays the Jobs scene and its job and assignment tables */
	/* Parameters:    BorderPane mainLayout – the main application layout       */
	/* 			      Main main – the main application window                   */
    /* Return Value:  void – displays the Jobs scene                            */
    /****************************************************************************/
    public static void showJobs(BorderPane mainLayout, Main main) 
    {
        Label jobsTitle = new Label("Jobs");
        jobsTitle.getStyleClass().add("clients-title");

        // Create columns for each piece of job information.
        TableView<String[]> jobTable = new TableView<>();
        TableColumn<String[], String> idColumn = new TableColumn<>("Job ID");
        TableColumn<String[], String> typeColumn = new TableColumn<>("Job Type");
        TableColumn<String[], String> specificTypeColumn = new TableColumn<>("Specific Type");
        TableColumn<String[], String> dateColumn = new TableColumn<>("Date");
        TableColumn<String[], String> startColumn = new TableColumn<>("Start Time");
        TableColumn<String[], String> endColumn = new TableColumn<>("End Time");
        TableColumn<String[], String> locationColumn = new TableColumn<>("Location");
        TableColumn<String[], String> photographerColumn = new TableColumn<>("Photographers");

        // Tell each column which position in the job array contains its value.
        idColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[0]));
        typeColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[1]));
        specificTypeColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[2]));
        dateColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[3]));
        startColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[4]));
        endColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[5]));
        locationColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[6]));
        photographerColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[7]));

        // Add the columns to the job table.
        jobTable.getColumns().add(idColumn);
        jobTable.getColumns().add(typeColumn);
        jobTable.getColumns().add(specificTypeColumn);
        jobTable.getColumns().add(dateColumn);
        jobTable.getColumns().add(startColumn);
        jobTable.getColumns().add(endColumn);
        jobTable.getColumns().add(locationColumn);
        jobTable.getColumns().add(photographerColumn);
        jobTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        jobTable.setPrefHeight(350);

        // Retrieve jobs from database.
        ObservableList<String[]> jobs = FXCollections.observableArrayList();

        try 
        {
            // Connect to the DB and retrieve job information.
            Connection connection = connect();
            Statement statement = connection.createStatement();
            ResultSet results = statement.executeQuery
            (
                "SELECT J.JobID, J.JobType, " + "NVL(E.EVEType, P.PORType), " + "TO_CHAR(J.JobEventDate, 'YYYY-MM-DD'), " + "J.JobStartTime, J.JobEndTime, J.JobEventLocation, " +
                "(SELECT LISTAGG(S.STAFirstName || ' ' || S.STALastName || " + "' (' || JA.JASRole || ')', ', ') " + "WITHIN GROUP (ORDER BY JA.JASRole) " +
                "FROM JOB_ASSIGNMENT JA " +
                "JOIN STAFF S ON JA.StaffID = S.StaffID " +
                "WHERE JA.JobID = J.JobID) " +
                "FROM JOB J " +
                "LEFT JOIN EVENT E ON J.JobID = E.EJobID " + "LEFT JOIN PORTRAIT P ON J.JobID = P.PJobID " +
                "ORDER BY J.JobID"
            );

            // Go through each job record returned by the query.
            while (results.next()) 
            {
                // Store the current job information in a String array.
                String[] job = 
                {
                    results.getString(1),
                    results.getString(2),
                    results.getString(3),
                    results.getString(4),
                    results.getString(5),
                    results.getString(6),
                    results.getString(7),
                    // Use an empty String if no photographers are assigned to the job.
                    results.getString(8) == null ? "" : results.getString(8)
                };

                jobs.add(job);
            }

            jobTable.setItems(jobs);

            results.close();
            statement.close();
            connection.close();

        }
        catch (Exception e) 
        {
            e.printStackTrace();
        }

        // Edit Job button.
        Button editJobButton = new Button("Edit Job");
        editJobButton.getStyleClass().add("add-button");
        editJobButton.setOnAction(event -> 
        {
            // Get the job currently selected in the table.
            String[] selectedJob = jobTable.getSelectionModel().getSelectedItem();

            // Check whether a job was selected.
            if (selectedJob == null) 
            {
                // Display a warning if no job was selected.
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("No Job Selected");
                alert.setHeaderText("Select a Job");
                alert.setContentText("Please select a job from the table first.");
                alert.showAndWait();

                return;
            }

            showJobForm(mainLayout, main, selectedJob);
        });

        // Delete Job button.
        Button deleteJobButton = new Button("Delete Job");
        deleteJobButton.getStyleClass().add("add-button");
        deleteJobButton.setOnAction(event -> 
        {
            // Get the job currently selected in the table.
            String[] selectedJob = jobTable.getSelectionModel().getSelectedItem();

            // Check whether a job was selected.
            if (selectedJob == null) 
            {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("No Job Selected");
                alert.setHeaderText("Select a Job");
                alert.setContentText("Please select a job from the table first.");
                alert.showAndWait();

                return;
            }

            // Ask the user to confirm the deletion.
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Delete Job");
            confirm.setHeaderText("Delete Job " + selectedJob[0] + "?");
            confirm.setContentText("Are you sure you want to delete this job?");

            java.util.Optional<ButtonType> result = confirm.showAndWait();

            // Only continue if the user confirms the deletion.
            if (result.isPresent() && result.get() == ButtonType.OK) 
            {
                try 
                {
                    //Connect to the DB.
                    Connection connection = connect();
                    // Check whether other records are connected to this job.
                    PreparedStatement check = connection.prepareStatement
                    (
                        "SELECT " +
                        "(SELECT COUNT(*) FROM CONTRACT WHERE JobID = ?) + " +
                        "(SELECT COUNT(*) FROM PROOF WHERE JobID = ?) + " +
                        "(SELECT COUNT(*) FROM PAYMENT WHERE JobID = ?) + " +
                        "(SELECT COUNT(*) FROM \"ORDER\" WHERE JobID = ?) " +
                        "FROM DUAL"
                    );

                    int jobID = Integer.parseInt(selectedJob[0]);

                    // Set the job ID for each part of the SQL query.
                    check.setInt(1, jobID);
                    check.setInt(2, jobID);
                    check.setInt(3, jobID);
                    check.setInt(4, jobID);

                    // Delete related photographer assignments.
                    PreparedStatement assignments = connection.prepareStatement("DELETE FROM JOB_ASSIGNMENT WHERE JobID = ?");
                    assignments.setInt(1, jobID);
                    assignments.executeUpdate();
                    assignments.close();

                    // Delete the specific job type record.
                    PreparedStatement specificJob = connection.prepareStatement(selectedJob[1].equals("Event")
                        ? "DELETE FROM EVENT WHERE EJobID = ?" : "DELETE FROM PORTRAIT WHERE PJobID = ?");
                    specificJob.setInt(1, jobID);
                    specificJob.executeUpdate();
                    specificJob.close();

                    // Delete the job.
                    PreparedStatement delete = connection.prepareStatement("DELETE FROM JOB WHERE JobID = ?");
                    delete.setInt(1, jobID);
                    delete.executeUpdate();
                    delete.close();
                    connection.close();

                    showJobs(mainLayout, main);

                }
                catch (Exception e) 
                {
                    e.printStackTrace();
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Database Error");
                    alert.setHeaderText("Unable to Delete Job");
                    alert.setContentText(e.getMessage());
                    alert.showAndWait();
                }
            }
        });

        // Create an HBox to hold the job management buttons.
        HBox jobManagement = new HBox(15);
        jobManagement.setAlignment(Pos.CENTER_LEFT);
        jobManagement.getChildren().addAll(editJobButton, deleteJobButton);

        // Create a title for the Photographer Assignments section.
        Label assignmentsTitle = new Label("Photographer Assignments");
        assignmentsTitle.getStyleClass().add("clients-title");

        // Create columns for each piece of assignment information.
        TableView<String[]> assignmentTable = new TableView<>();
        TableColumn<String[], String> assignmentJobColumn = new TableColumn<>("Job ID");
        TableColumn<String[], String> assignmentStaffColumn = new TableColumn<>("Staff ID");
        TableColumn<String[], String> assignmentNameColumn = new TableColumn<>("Photographer");
        TableColumn<String[], String> assignmentRoleColumn = new TableColumn<>("Role");

        // Tell each column which position in the assignment array contains its value.
        assignmentJobColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[0]));
        assignmentStaffColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[1]));
        assignmentNameColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[2]));
        assignmentRoleColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[3]));

        // Add the columns to the photographer assignments table.
        assignmentTable.getColumns().add(assignmentJobColumn);
        assignmentTable.getColumns().add(assignmentStaffColumn);
        assignmentTable.getColumns().add(assignmentNameColumn);
        assignmentTable.getColumns().add(assignmentRoleColumn);
        assignmentTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        assignmentTable.setPrefHeight(220);

        // Retrieve photographer assignments from database.
        ObservableList<String[]> assignments = FXCollections.observableArrayList();

        try 
        {
            // Connect to the DB and retrieve photographer assignments including staff names and roles.
            Connection connection = connect();
            Statement statement = connection.createStatement();
            ResultSet results = statement.executeQuery
            (
                "SELECT JA.JobID, JA.StaffID, " + "S.STAFirstName || ' ' || S.STALastName, JA.JASRole " +
                "FROM JOB_ASSIGNMENT JA " +
                "JOIN STAFF S ON JA.StaffID = S.StaffID " +
                "ORDER BY JA.JobID, JA.JASRole"
            );

            // Go through each assignment record returned by the query.
            while (results.next()) 
            {
                // Store the current assignment information in a String array.
                String[] assignment = 
                {
                    results.getString(1),
                    results.getString(2),
                    results.getString(3),
                    results.getString(4)
                };

                assignments.add(assignment);
            }

            assignmentTable.setItems(assignments);

            results.close();
            statement.close();
            connection.close();

        } 
        catch (Exception e) 
        {
            e.printStackTrace();
        }

        // Assign Photographer button.
        Button assignButton = new Button("Assign Photographer");
        assignButton.getStyleClass().add("add-button");
        assignButton.setOnAction(event -> showAssignmentForm(mainLayout, main, null, jobTable.getSelectionModel().getSelectedItem()));

        // Edit Assignment button.
        Button editAssignmentButton = new Button("Edit Assignment");
        editAssignmentButton.getStyleClass().add("add-button");
        editAssignmentButton.setOnAction(event -> 
        {
            // Get the assignment currently selected in the table.
            String[] selectedAssignment = assignmentTable.getSelectionModel().getSelectedItem();

            // Check whether an assignment was selected.
            if (selectedAssignment == null) 
            {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("No Assignment Selected");
                alert.setHeaderText("Select an Assignment");
                alert.setContentText("Please select an assignment from the table first.");
                alert.showAndWait();

                return;
            }

            showAssignmentForm(mainLayout, main, selectedAssignment, null);
        });

        // Remove Assignment button.
        Button removeAssignmentButton = new Button("Remove Assignment");
        removeAssignmentButton.getStyleClass().add("add-button");
        removeAssignmentButton.setOnAction(event -> 
        {
            // Get the assignment currently selected in the table.
            String[] selectedAssignment = assignmentTable.getSelectionModel().getSelectedItem();

            // Check whether an assignment was selected.
            if (selectedAssignment == null) 
            {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("No Assignment Selected");
                alert.setHeaderText("Select an Assignment");
                alert.setContentText("Please select an assignment from the table first.");
                alert.showAndWait();

                return;
            }

            // Ask the user to confirm the removal.
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Remove Assignment");
            confirm.setHeaderText("Remove Photographer Assignment?");
            confirm.setContentText("Are you sure you want to remove this photographer from the job?");

            java.util.Optional<ButtonType> result = confirm.showAndWait();

            // Only continue if the user confirms the removal.
            if (result.isPresent() && result.get() == ButtonType.OK) 
            {
                try 
                {
                    //Connect to the DB and remove the selected assignment.
                    Connection connection = connect();
                    PreparedStatement delete = connection.prepareStatement("DELETE FROM JOB_ASSIGNMENT WHERE JobID = ? AND StaffID = ?");
                    delete.setInt(1, Integer.parseInt(selectedAssignment[0]));
                    delete.setInt(2, Integer.parseInt(selectedAssignment[1]));
                    delete.executeUpdate();
                    delete.close();
                    connection.close();

                    showJobs(mainLayout, main);

                } 
                catch (Exception e) 
                {
                    // Display an error if the assignment could not be removed.
                    e.printStackTrace();
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Database Error");
                    alert.setHeaderText("Unable to Remove Assignment");
                    alert.setContentText(e.getMessage());
                    alert.showAndWait();
                }
            }
        });

        // Create an HBox to hold the assignment management buttons.
        HBox assignmentManagement = new HBox(15);
        assignmentManagement.setAlignment(Pos.CENTER_LEFT);
        assignmentManagement.getChildren().addAll(assignButton, editAssignmentButton, removeAssignmentButton);

        // Create a VBox to organize the job and assignment sections.
        VBox jobsLayout = new VBox(15);
        jobsLayout.setAlignment(Pos.TOP_LEFT);
        jobsLayout.setPadding(new Insets(30));
        jobsLayout.getChildren().addAll(jobsTitle, jobTable, jobManagement, assignmentsTitle, assignmentTable, assignmentManagement);

        // Place the Jobs layout inside a ScrollPane.
        ScrollPane scrollPane = new ScrollPane(jobsLayout);
        scrollPane.setFitToWidth(true);

        mainLayout.setCenter(scrollPane);
        main.showBackButton();
    }

    /***************************************************************************/
    /* Function name: showJobForm                                              */
    /* Description:   Displays the form to edit an existing job                */
    /* Parameters:    BorderPane mainLayout – the main application layout      */
    /* 			      Main main – the main application window                  */
    /* 			      String[] job – the selected job's existing information   */
    /* Return Value: void – displays and processes the Edit Job form           */
    /***************************************************************************/
    private static void showJobForm(BorderPane mainLayout, Main main, String[] job) 
    {
        Dialog<ButtonType> dialog = new Dialog<>();

        // Set the dialog title and header.
        dialog.setTitle("Edit Job");
        dialog.setHeaderText("Update Job Information");

        ButtonType saveButton = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButton, ButtonType.CANCEL);

        // Create a ComboBox for selecting the job type..
        ComboBox<String> typeBox = new ComboBox<>();
        typeBox.getItems().addAll("Event", "Portrait");
        typeBox.setPromptText("Select Job Type");

        // Create a ComboBox for selecting the specific job type.
        ComboBox<String> specificTypeBox = new ComboBox<>();

        // Create fields for entering the job date, times, and location.
        TextField dateField = new TextField();
        TextField startField = new TextField();
        TextField endField = new TextField();
        TextField locationField = new TextField();

        // Set example text to show the expected format for each field.
        dateField.setPromptText("YYYY-MM-DD");
        startField.setPromptText("Example: 09:00");
        endField.setPromptText("Example: 17:00");
        locationField.setPromptText("Enter job location");

        // Update the available specific types based on the selected job type.
        typeBox.setOnAction(event -> 
        {
            specificTypeBox.getItems().clear();

            // Display event types if Event is selected.
            if (typeBox.getValue().equals("Event")) 
            {
                specificTypeBox.getItems().addAll("Wedding", "Graduation", "Awards Ceremony", "Conference", "Reception", "Other");
            }
            // Display portrait types if Portrait is selected.
            else if (typeBox.getValue().equals("Portrait")) 
            {
                specificTypeBox.getItems().addAll("Individual", "Family", "Group");
            }
        });

        // Fill in the existing job information.
        typeBox.setValue(job[1]);

        // Load the available specific types based on the existing job type.
        if (job[1].equals("Event")) 
        {
            specificTypeBox.getItems().addAll("Wedding", "Graduation", "Awards Ceremony", "Conference", "Reception", "Other");
        } 
        else
        {
            specificTypeBox.getItems().addAll("Individual", "Family", "Group");
        }

        // Fill in the remaining fields using the selected job's information.
        specificTypeBox.setValue(job[2]);
        dateField.setText(job[3]);
        startField.setText(job[4]);
        endField.setText(job[5]);
        locationField.setText(job[6]);

        // Create a GridPane to organize the form fields.
        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(20));

        // Add each label and its corresponding input field to the form.
        form.add(new Label("Job Type:"), 0, 0);
        form.add(typeBox, 1, 0);
        form.add(new Label("Specific Type:"), 0, 1);
        form.add(specificTypeBox, 1, 1);
        form.add(new Label("Event Date:"), 0, 2);
        form.add(dateField, 1, 2);
        form.add(new Label("Start Time:"), 0, 3);
        form.add(startField, 1, 3);
        form.add(new Label("End Time:"), 0, 4);
        form.add(endField, 1, 4);
        form.add(new Label("Location:"), 0, 5);
        form.add(locationField, 1, 5);

        dialog.getDialogPane().setContent(form);

        java.util.Optional<ButtonType> result = dialog.showAndWait();

        // Continue only if the user selected Save.
        if (result.isPresent() && result.get() == saveButton) 
        {
            // Check that all fields are filled in.
            if (typeBox.getValue() == null ||
                specificTypeBox.getValue() == null ||
                dateField.getText().trim().isEmpty() ||
                startField.getText().trim().isEmpty() ||
                endField.getText().trim().isEmpty() ||
                locationField.getText().trim().isEmpty()) 
            {
                // Display a warning if any fields are empty.
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Missing Information");
                alert.setHeaderText("Incomplete Job Information");
                alert.setContentText("Please fill in all fields.");
                alert.showAndWait();

                return;
            }

            try  
            {
                // Validate the date.
                java.sql.Date.valueOf(dateField.getText().trim());

                // Connect to the DB.
                Connection connection = connect();

                // Get the ID of the selected job.
                int jobID = Integer.parseInt(job[0]);

                // Create a SQL statement to update the selected job.
                String sql = "UPDATE JOB SET JobType = ?, " + "JobEventDate = TO_DATE(?, 'YYYY-MM-DD'), " + "JobStartTime = ?, JobEndTime = ?, JobEventLocation = ? " +
                             "WHERE JobID = ?";

                PreparedStatement update = connection.prepareStatement(sql);

                // Set the SQL parameters using the updated job information.
                update.setString(1, typeBox.getValue());
                update.setString(2, dateField.getText().trim());
                update.setString(3, startField.getText().trim());
                update.setString(4, endField.getText().trim());
                update.setString(5, locationField.getText().trim());
                update.setInt(6, jobID);
                update.executeUpdate();
                update.close();

                // Delete the previous EVENT or PORTRAIT record before inserting the updated one.
                PreparedStatement deleteSpecific = connection.prepareStatement(job[1].equals("Event")
                    ? "DELETE FROM EVENT WHERE EJobID = ?" : "DELETE FROM PORTRAIT WHERE PJobID = ?");

                deleteSpecific.setInt(1, jobID);
                deleteSpecific.executeUpdate();
                deleteSpecific.close();

                // Insert the specific EVENT or PORTRAIT record.
                String specificSQL;

                // Create an INSERT statement for the EVENT table if the job is an event.
                if (typeBox.getValue().equals("Event")) 
                {
                    specificSQL = "INSERT INTO EVENT (EJobID, EVEType) VALUES (?, ?)";
                }
                // Otherwise, create an INSERT statement for the PORTRAIT table.
                else 
                {
                    specificSQL = "INSERT INTO PORTRAIT (PJobID, PORType) VALUES (?, ?)";
                }

                PreparedStatement specificInsert = connection.prepareStatement(specificSQL);

                // Set the JobID and specific job type.
                specificInsert.setInt(1, jobID);
                specificInsert.setString(2, specificTypeBox.getValue());
                specificInsert.executeUpdate();
                specificInsert.close();

                connection.close();

                showJobs(mainLayout, main);

            } 
            catch (Exception e) 
            {
                // Display an error if the job could not be saved.
                e.printStackTrace();
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Database Error");
                alert.setHeaderText("Unable to Save Job");
                alert.setContentText("Check that the date is YYYY-MM-DD and that all information is valid." + e.getMessage());
                alert.showAndWait();
            }
        }
    }

    /*****************************************************************************/
    /* Function name: showAssignmentForm                                         */
    /* Description:   Displays the form to add or edit a photographer assignment */
    /* Parameters:    BorderPane mainLayout – the main application layout        */
    /* 			      Main main – the main application window                    */
    /* 			      String[] assignment – the existing assignment information  */
    /*                                      being edited                         */
    /* 			      String[] selectedJob – the selected job's information      */
    /* 									     from the JOBS table                 */
    /* Return Value:  void – displays and processes the assignment form          */
    /*****************************************************************************/
    private static void showAssignmentForm(BorderPane mainLayout, Main main, String[] assignment, String[] selectedJob) 
    {
        // Check whether an existing assignment is being edited.
        boolean editing = assignment != null;

        Dialog<ButtonType> dialog = new Dialog<>();

        // Set the dialog title and header based on whether an assignment is being edited or added.
        if (editing) 
        {
            dialog.setTitle("Edit Photographer Assignment");
            dialog.setHeaderText("Update Assignment Information");
        } 
        else 
        {
            dialog.setTitle("Assign Photographer");
            dialog.setHeaderText("Enter Assignment Information");
        }

        // Add Save and Cancel buttons to the dialog.
        ButtonType saveButton = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButton, ButtonType.CANCEL);

        // Create a ComboBox for selecting a job.
        ComboBox<String> jobBox = new ComboBox<>();
        jobBox.setPromptText("Select Job");

        // Create a field for entering the photographer's Staff ID.
        TextField photographerField = new TextField();
        photographerField.setPromptText("Enter Photographer Staff ID");

        // Create a ComboBox for selecting the photographer's role.
        ComboBox<String> roleBox = new ComboBox<>();
        roleBox.getItems().addAll("Primary", "Assistant");
        roleBox.setPromptText("Select Role");

        try
        {
            //Connect to the DB and retrieve job information.
            Connection connection = connect();
            Statement jobStatement = connection.createStatement();
            ResultSet jobResults = jobStatement.executeQuery
            (
                "SELECT J.JobID, J.JobType, " + "NVL(E.EVEType, P.PORType) " +
                "FROM JOB J " +
                "LEFT JOIN EVENT E ON J.JobID = E.EJobID " + "LEFT JOIN PORTRAIT P ON J.JobID = P.PJobID " +
                "ORDER BY J.JobID"
            );

            // Go through each job record returned by the query.
            while (jobResults.next()) 
            {
                // Go through each job record returned by the query.
                jobBox.getItems().add(jobResults.getString(1) + " - " + jobResults.getString(2) + " - " + jobResults.getString(3));
            }

            jobResults.close();
            jobStatement.close();
            connection.close();

        } 
        catch (Exception e)
        {

            // Display an error if the job information could not be loaded.
            e.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Database Error");
            alert.setHeaderText("Unable to Load Assignment Information");
            alert.setContentText(e.getMessage());
            alert.showAndWait();

            return;
        }

        // Fill in existing information when editing.
        if (editing) 
        {
            // Find and select the job currently assigned to the photographer.
            for (String jobOption : jobBox.getItems()) 
            {
                if (jobOption.startsWith(assignment[0] + " - ")) 
                {
                    jobBox.setValue(jobOption);
                    break;
                }
            }

            // Fill in the photographer's Staff ID and assigned role.
            photographerField.setText(assignment[1]);
            roleBox.setValue(assignment[3]);
        }
        // Preselect the job if one was selected in the Jobs table.
        else if (selectedJob != null) 
        {
            // Find and select the job from the Jobs table.
            for (String jobOption : jobBox.getItems()) 
            {
                if (jobOption.startsWith(selectedJob[0] + " - ")) 
                {
                    jobBox.setValue(jobOption);
                    break;
                }
            }
        }

        // Create a GridPane to organize the form fields.
        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(20));
        form.add(new Label("Job:"), 0, 0);
        form.add(jobBox, 1, 0);
        form.add(new Label("Photographer Staff ID:"), 0, 1);
        form.add(photographerField, 1, 1);
        form.add(new Label("Role:"), 0, 2);
        form.add(roleBox, 1, 2);

        dialog.getDialogPane().setContent(form);

        // Wait for Save or Cancel.
        java.util.Optional<ButtonType> result = dialog.showAndWait();

        // Continue only if the user selected Save.
        if (result.isPresent() && result.get() == saveButton) 
        {
            // Check that all required fields contain information.
            if (jobBox.getValue() == null ||
                photographerField.getText().trim().isEmpty() ||
                roleBox.getValue() == null) 
            {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Missing Information");
                alert.setHeaderText("Incomplete Assignment Information");
                alert.setContentText("Please select a job, enter a photographer Staff ID, and select a role.");
                alert.showAndWait();

                return;
            }

            try 
            {
                // Connect to the DB and get Job ID from the selected job.
                int jobID = Integer.parseInt(jobBox.getValue().substring(0, jobBox.getValue().indexOf(" - ")));
                int staffID = Integer.parseInt(photographerField.getText().trim());
                Connection connection = connect();

                // Update the existing assignment if editing.
                if (editing) 
                {
                    // Update the selected assignment.
                    String sql =
                        "UPDATE JOB_ASSIGNMENT SET JobID = ?, StaffID = ?, JASRole = ? " +
                        "WHERE JobID = ? AND StaffID = ?";

                    PreparedStatement update = connection.prepareStatement(sql);

                    // Set the SQL parameters using the updated assignment information.
                    update.setInt(1, jobID);
                    update.setInt(2, staffID);
                    update.setString(3, roleBox.getValue());
                    update.setInt(4, Integer.parseInt(assignment[0]));
                    update.setInt(5, Integer.parseInt(assignment[1]));
                    update.executeUpdate();
                    update.close();
                }
                else
                {
                    // Create a SQL statement to insert the assignment information.
                    String sql = "INSERT INTO JOB_ASSIGNMENT (JobID, StaffID, JASRole) " + "VALUES (?, ?, ?)";
                    PreparedStatement insert = connection.prepareStatement(sql);

                    // Set the SQL parameters using the new assignment information.
                    insert.setInt(1, jobID);
                    insert.setInt(2, staffID);
                    insert.setString(3, roleBox.getValue());
                    insert.executeUpdate();
                    insert.close();
                }

                connection.close();

                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Success");

                // Refresh both tables.
                showJobs(mainLayout, main);

            } 
            catch (Exception e) 
            {
                // Display an error if the assignment could not be saved.
                e.printStackTrace();
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Database Error");
                alert.setHeaderText("Unable to Save Assignment");
                alert.setContentText("Check that the Staff ID is valid and that the photographer " + "is not already assigned to this job.\n\n" + e.getMessage());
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
