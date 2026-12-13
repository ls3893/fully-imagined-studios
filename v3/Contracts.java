import javafx.geometry.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.collections.*;
import javafx.beans.property.ReadOnlyStringWrapper;
import java.sql.*;
// Sub-menu to view, add, edit, and delete contracts.
// CODED BY: Leslie Sintes
public class Contracts {
	//Displays Contracts scene
	public static void showContracts(BorderPane mainLayout, Main main)
	{
		Label contractsTitle = new Label("Contracts");
		contractsTitle.getStyleClass().add("clients-title");
		
		//Creating columns for each attribute of contract entity
		TableView<String[]> contractTable = new TableView<>();
		TableColumn<String[], String> idColumn = new TableColumn<>("Contract ID");
		TableColumn<String[], String> dateColumn = new TableColumn<>("Date");
		TableColumn<String[], String> mailedColumn = new TableColumn<>("Date Mailed");
		TableColumn<String[], String> signedColumn = new TableColumn<>("Date Signed");
		TableColumn<String[], String> requestColumn = new TableColumn<>("Additional Requests");
		TableColumn<String[], String> jobIDColumn = new TableColumn<>("Job ID");
		
		//Connect table columns to contract data
		idColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[0]));
		dateColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[1]));
		mailedColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[2]));
		signedColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[3]));
		requestColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[4]));
		jobIDColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()[5]));
		
		//Add columns to the contracts table
		contractTable.getColumns().add(idColumn);
		contractTable.getColumns().add(dateColumn);
		contractTable.getColumns().add(mailedColumn);
		contractTable.getColumns().add(signedColumn);
		contractTable.getColumns().add(requestColumn);
		contractTable.getColumns().add(jobIDColumn);
		contractTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
		contractTable.setPrefHeight(350);
		
		//Retrieve contracts from database
		ObservableList<String[]> contracts = FXCollections.observableArrayList();
		
		try
		{	//Connecting to DB and retrieving contract information
			Connection connection = connect();
			Statement statement = connection.createStatement();
			ResultSet results = statement.executeQuery(
				//TODO: adjust for null values!!
				"SELECT ContractID, TO_CHAR(C.CONDate, 'YYYY-MM-DD'), " +
				 	   "TO_CHAR(C.CONDateMailed, 'YYYY-MM-DD'), " +
				 	   "TO_CHAR(C.CONDateSigned, 'YYYY-MM-DD'), " +
				 	   "CONAdditionalRequests, JobID " +
				"FROM CONTRACT C"
			);
			
			//Iterate through each contract record returned from query
			while(results.next())
			{	//Store current/selected contract info into a string array
				String[] contract =
				{
					results.getString(1),
					results.getString(2),
					results.getString(3),
					results.getString(4),
					results.getString(5),
					results.getString(6)
				};
				
				contracts.add(contract);
			}
			
			contractTable.setItems(contracts);
			
			results.close();
			statement.close();
			connection.close();
			
		}
		catch(Exception e)
		{
			e.printStackTrace();
		}
		
		//Add contract button
		Button addContractButton = new Button("Add Contract");
		addContractButton.getStyleClass().add("add-button");
		addContractButton.setOnAction(event -> showContractForm(mainLayout, main, null));
		
		
		//Edit contract button
		Button editContractButton = new Button("Edit Contract");
		editContractButton.getStyleClass().add("add-button");
		editContractButton.setOnAction(event ->
		{	
			//Get the contract currently selected in the table
			String[] selectedContract = contractTable.getSelectionModel().getSelectedItem();
			
			//Check whether a contract was selected
			if(selectedContract == null)
			{
				Alert alert  = new Alert(Alert.AlertType.WARNING);
				alert.setTitle("No Contract Selected");
				alert.setHeaderText("Select a Contract");
				alert.setContentText("Please select a contract from the table first.");
				alert.showAndWait();
				return;
			}
			
			showContractForm(mainLayout, main, selectedContract);
		});
		
		  // Delete Contract button.
        Button deleteContractButton = new Button("Delete Contract");
        deleteContractButton.getStyleClass().add("add-button");
        deleteContractButton.setOnAction(event -> 
        {
        	  // Get the job currently selected in the table.
            String[] selectedContract = contractTable.getSelectionModel().getSelectedItem();

            // Check whether a job was selected.
            if (selectedContract == null) 
            {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("No Contract Selected");
                alert.setHeaderText("Select a Contract");
                alert.setContentText("Please select a contract from the table first.");
                alert.showAndWait();

                return;
            }
            
            // Ask the user to confirm the deletion.
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Delete Contract");
            confirm.setHeaderText("Delete Contract " + selectedContract[0] + "?");
            confirm.setContentText("Are you sure you want to delete this contract?");

            java.util.Optional<ButtonType> result = confirm.showAndWait();
            
            //Only continue if the user confirms the deletion.
            if (result.isPresent() && result.get() == ButtonType.OK) 
            {
                try 
                {
                	//Connect to the DB.
                    Connection connection = connect();
                    //TODO: see if this works upon execution, can't test on sql dvlpr
                    PreparedStatement check = connection.prepareStatement(
                        "SELECT " +
                        "(SELECT COUNT(*) FROM CONTRACT WHERE ContractID = ?) + " +
                        "FROM DUAL"
                    );

                    int contractID = Integer.parseInt(selectedContract[0]);
                    
                    // Set the job ID for each part of the SQL query.
                    check.setInt(1, contractID);
                    
                    // Delete the contract.
                    PreparedStatement delete = connection.prepareStatement("DELETE FROM CONTRACT WHERE ContractID = ?");
                    delete.setInt(1, contractID);
                    delete.executeUpdate();
                    delete.close();
                    connection.close();

                    showContracts(mainLayout, main);

                }
                catch (Exception e) 
                {
                    e.printStackTrace();
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Database Error");
                    alert.setHeaderText("Unable to Delete Contract");
                    alert.setContentText(e.getMessage());
                    alert.showAndWait();
                }
            }
        });
        
        // Create an HBox to hold the contract management buttons.
        HBox contractManagement = new HBox(15);
        contractManagement.setAlignment(Pos.CENTER_LEFT);
        contractManagement.getChildren().addAll(addContractButton, editContractButton, deleteContractButton);
        
    	  // Create a VBox to organize the contract section.
        VBox contractsLayout = new VBox(15);
        contractsLayout.setAlignment(Pos.TOP_LEFT);
        contractsLayout.setPadding(new Insets(30));
        contractsLayout.getChildren().addAll(contractsTitle, contractTable, contractManagement);

        // Place the Contracts layout inside a ScrollPane.
        ScrollPane scrollPane = new ScrollPane(contractsLayout);
        scrollPane.setFitToWidth(true);

        mainLayout.setCenter(scrollPane);
        main.showBackButton();
        
	}
	
	//Displays the add or edit Contract form
	private static void showContractForm(BorderPane mainLayout, Main main, String[] contract)
	{	
		//Check whether an existing contract is being edited
		boolean editing = contract != null;
		
		Dialog<ButtonType> dialog = new Dialog<>();
		
		//Set the dialog title and header based on whether an appointment
		//is being edited or added
		if(editing)
		{
			dialog.setTitle("Edit Contract");
			dialog.setHeaderText("Update Contract Information");
		}
		else
		{
			dialog.setTitle("Add Contract");
			dialog.setHeaderText("Enter Contract Information");
		}
		
		//Adding save and cancel buttons
		ButtonType saveButton = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
		dialog.getDialogPane().getButtonTypes().addAll(saveButton, ButtonType.CANCEL);
	
		//Create fields for entering the contract information
		TextField dateField = new TextField();
		TextField mailedField = new TextField();
		TextField signedField = new TextField();
		TextField requestField = new TextField();
		//Set example text to show the expected format for each field
		dateField.setPromptText("YYYY-MM-DD");
		mailedField.setPromptText("YYYY-MM-DD");
		signedField.setPromptText("YYYY-MM-DD");
		requestField.setPromptText("Enter Any Additional Requests");
		
		//Fill in existing information when editing
		if(editing)
		{	
			// Fill in the remaining fields using the selected job's information.
            dateField.setText(contract[1]);
            mailedField.setText(contract[2]);
            signedField.setText(contract[3]);
            requestField.setText(contract[4]);
		}
		
		    // Create a GridPane to organize the form fields.
        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.setPadding(new Insets(20));
        // Add each label and its corresponding input field to the form.
        form.add(new Label("Contract Date:"), 0, 2);
        form.add(dateField, 1, 2);
        form.add(new Label("Date Mailed:"), 0, 2);
        form.add(mailedField, 1, 2);
        form.add(new Label("Date Signed:"), 0, 2);
        form.add(signedField, 1, 2);
        form.add(new Label("Additional Requests:"), 0, 5);
        form.add(requestField, 1, 5);
        

        dialog.getDialogPane().setContent(form);

        java.util.Optional<ButtonType> result = dialog.showAndWait();
        
        
        //TODO: function for continue if user selected save
       
    
	}
	
	
	
	// Connects to the DB.
	private static Connection connect() throws ClassNotFoundException, SQLException {
		String url = "jdbc:oracle:thin:@localhost:1521:xe";
		String user = "ls3893";
		String password = "desales";

		System.out.println("Connecting to Database");
		Class.forName("oracle.jdbc.driver.OracleDriver");
		Connection connection = DriverManager.getConnection(url, user, password);
		System.out.println(connection.toString());
		System.out.println("Connection Success");
		return connection;

	}
}
