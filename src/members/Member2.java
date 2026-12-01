package members;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

import main.*;
public class Member2 extends Member{
	
	private Connection conn;
	
	
	public Member2(Connection connection)
	{
		this.conn = connection;
	}
	
	@Override
	public void CreateRecord(Connection conn, int chosenTable) {
		ArrayList<String> selectedUnits = null;
		String newItemCode = null;
		String newItemName = null;
		String itemCategory = null;
		String regdate = null;
		String itemUnit = null;
		String Description = null;
		int entryNumber = 1;
		boolean quits = false;
		boolean isFinishedCreating = false;
		try
		{
			
			newItemCode = generateNewItemCode();
			
			Scanner scInput = new Scanner(System.in);
			
			while(!quits)
			{
				
				System.out.println("New generated item code: " + newItemCode);
				newItemName = getItemName(scInput);
				quits = newItemName.equals("-1");
				if(quits)
				{
					break;
				}
				
				
				itemCategory = getItemCategory(scInput, newItemCode, newItemName);
				quits = itemCategory == null;
				if(quits)
				{
					break;
				}
				
				
				itemUnit = getItemUnit(scInput, newItemCode, newItemName, itemCategory);
				quits = itemUnit == null;
				if(quits)
				{
					break;
				}
				
				Description = createItemDescription(scInput, newItemCode, newItemName, itemCategory, itemUnit);
				quits = Description.equals("-1");
				if(quits)
				{
					break;
				}					
				isFinishedCreating = finalize(scInput, newItemCode, newItemName, itemCategory, itemUnit, Description);
				
				if(isFinishedCreating)
				{
					String present = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
					PreparedStatement insertItem = conn.prepareStatement("INSERT INTO items (itemcode, itemname, category, regdate, unit, packspec) VALUES (?, ?, ?, ?, ?, ?)");
					insertItem.setString(1, newItemCode);
					insertItem.setString(2, newItemName);
					insertItem.setString(3, itemCategory);
					insertItem.setString(4, present);
					insertItem.setString(5, itemUnit);
					insertItem.setString(6, Description);
					insertItem.executeUpdate();
					
					
					
					System.out.println("Item recorded!");
					quits = true;
				}
		    }
			
		}
		catch(Exception e)
		{
			e.printStackTrace();
		}
	}

	@Override
	public void ReadRecord(Connection conn, int chosenTable) {
		// TODO Auto-generated method stub
		String line1 = "SELECT itemcode, itemname, category,";
		String line2 = "	   unit, itemstat, regdate, packspec ";
		String line3 = "FROM   items ";
		
		String finalStatement = line1 + line2 + line3;
		
		Scanner sc = new Scanner(System.in);
		try {
			Helpers.TitleScreen();
			PreparedStatement statement = conn.prepareStatement(finalStatement);
			ResultSet result = statement.executeQuery();
			while(result.next())
			{

				String code = result.getString("itemcode");
				String name = result.getString("itemname");
				String category = result.getString("category");
				String itemState = result.getString("itemstat");
				String date = result.getString("regdate");
				String unit = result.getString("unit");
				String unitDesc = result.getString("packspec");
			
				
				displayItem(code, name, category, itemState, unit, date, unitDesc);
			}
			
			Helpers.Bar();
			System.out.println("Press enter to go back: ");
			sc.nextLine();
			
			
		} catch (SQLException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		
	}

	@Override
	public void UpdateRecord(Connection conn, int chosenTable) {
		// TODO Auto-generated method stub
		
		boolean quits = false;
		boolean confirmCreate = false;
		
		boolean isValidInput = false;
		boolean hasInputted = false;
		
		String chosenCode = null;
		
		String newItemCode = null;
		String itemName = null;
		String itemCategory = null;
		String itemUnit = null;
		String present = null;
		String updatedDescription = null;
		
		while(!quits)
		{
		
			Scanner sc = new Scanner(System.in);
			chosenCode = chooseCode(sc, conn);
			
			quits = chosenCode.equals("-1");
			if(quits)
			{
				break;
			}
			
			updatedDescription = updateDescription(chosenCode, sc);
			quits = updatedDescription.equals("-1");
			if(quits)
			{
				break;
			}
			
			confirmCreate = false;
		
				while(!isValidInput)
				{
					try
					{
						PreparedStatement oldItem = conn.prepareStatement("SELECT * FROM items WHERE itemcode = ?");
						oldItem.setString(1, chosenCode);
						ResultSet rs = oldItem.executeQuery();
						
						String confirm = null;
						newItemCode = generateNewItemCode();
						Helpers.TitleScreen();
						while(rs.next())
						{
							
							itemName = rs.getString("itemname");
							itemCategory = rs.getString("category");
							itemUnit = rs.getString("unit");
							present = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));					
						}
		
						displayItem(newItemCode, itemName, itemCategory, "Active", itemUnit, present, updatedDescription);
						
						Helpers.Bar();
						System.out.println("NOTE: Confirmation discontinues the old itemcode (" + chosenCode + ")");
						if(hasInputted && !isValidInput)
						{
							if(!confirm.equals("y") || !confirm.equals("n"))
							{
								System.out.println("Please type y or n only (case-sensitive)!");
							}
							hasInputted = false;
						}
						System.out.printf("Do you want to confirm (y/n, case-sensitive)?:  ");
						confirm = sc.nextLine();
						
						if(confirm.length() == 1)
						{
							hasInputted = true;
							isValidInput = confirm.equals("y") || confirm.equals("n");
						}
						
						if(isValidInput)
						{
							quits = true;
							confirmCreate = confirm.equals("y");
						}
					}
					catch (Exception e)
					{
						e.printStackTrace();
					}
				}
				
			}
			
		if(confirmCreate)
		{
			createItem(newItemCode, itemName, itemCategory, itemUnit, present, updatedDescription, conn);
			updateItemState(chosenCode, "Discontinued", conn);
		}
	}
	
		
	
	@Override
	public void SearchRecord(Connection conn, int chosenTable) {
		// TODO Auto-generated method stub
		boolean isFinished = false;
		Scanner sc = new Scanner(System.in);
		
		String chosenSearch = null;
		while(!isFinished)
		{
			chosenSearch = chosenSearchMode(sc);
			
			switch(chosenSearch.charAt(0))
			{
				case 'A':
					searchByCode(conn, sc);
					break;
				case 'B':
					searchByDescription(conn, sc);
					break;
				case 'C':
					searchByCategory(conn, sc);
					break;
				case 'D':
					searchByItemUnit(conn, sc);
					break;
				case 'E':
					searchByItemState(conn, sc);
					break;
				case 'F':
					isFinished = true;
					break;
			}
		}
		
	}
	
	
	@Override
	public void DeleteRecord(Connection conn, int chosenTable) {
		// TODO Auto-generated method stub
		String codeNumber = null;
		boolean isFinished = false;
		boolean itemExists = false;
		boolean reqExists = false;
		Scanner sc = new Scanner(System.in);
		String itemCode = null;
		String input = null;
		
		while(!isFinished)
		{
			Helpers.TitleScreen();
			System.out.println("Delete Record");
			Helpers.Bar();
			System.out.println("Input item code (input -1 to go back, make sure to add leading 0s): ");
			System.out.printf("IT-");
			codeNumber = sc.nextLine();
			itemCode = "IT-"+codeNumber;
			itemExists = searchRows("SELECT * FROM items WHERE itemcode = ?", conn, itemCode);
			
			if(!itemExists)
			{
				
				System.out.println("Record doesn't exist! Press enter to go back");
				input = sc.nextLine();
			}
			else
			{
				reqExists = searchRows("SELECT * FROM requestlines WHERE itemcode = ?", conn, itemCode);
				if(reqExists)
				{
					System.out.println("Item Record is under a request line! Press enter to go back and input another item code.");
					input = sc.nextLine();
				}
				else
				{
					boolean hasInputted = false;
					boolean isValidInput = false;
					while(!isValidInput)
					{
						if(hasInputted && !isValidInput)
						{
							System.out.println("Please type y or n only (case-sensitive)!");
						}
						System.out.println("Do you want to delete this item? (y/n, case-sensitive): ");
						input = sc.nextLine();
						
						if(input.length() == 1)
						{
							hasInputted = true;
							isValidInput = input.equals("y") || input.equals("n");
						}
					}
					
					if(input.equals("y"))
					{
						try {
							PreparedStatement delete = conn.prepareStatement("DELETE FROM items where itemcode = ?");
							delete.setString(1, itemCode);
							delete.executeUpdate();
							System.out.println("Delete successful!");
						} catch (SQLException e) {
							// TODO Auto-generated catch block
							e.printStackTrace();
						}
					}
				}
			}
		}
	}

	
	@Override
	public void MySQLReport(Connection conn) {
		// TODO Auto-generated method stub
		String line1 = "SELECT		i.itemcode, i.itemname, i.unit, ";
		String line2 = "			SUM(rl.reqqty) AS requestedTotal, SUM(rl.apprqty) AS approvedTotal, COUNT(DISTINCT r.req_no) ";
		String line3 = "FROM 		items i 	JOIN	requestlines rl ";
		String line4 = "						ON 		i.itemcode = rl.itemcode ";
		String line5 = "						JOIN 	requests r ";
		String line6 = "						ON 		rl.req_no = r.req_no ";
		String line7 = "WHERE		r.decided 	IS NOT NULL ";
		String line8 = "AND			r.reqstat = ? ";
		String line9 = "AND 		rl.linestat = ? ";
		String line10 ="GROUP BY 	i.itemcode ";
		String line11 ="ORDER BY	approvedTotal DESC, i.itemcode ASC;";
		
		String finalstatement = line1+line2+line3+line4+line5+line6+line7+line8+line9+line10+line11;
		Scanner sc = new Scanner(System.in);
		try {
			String itemcode = null;
			String itemname = null;
			String unit = null;
			String reqqty = null;
			String apprqty = null;
			String countDistReq = null;
			PreparedStatement report = conn.prepareStatement(finalstatement);
			report.setString(1, "Approved");
			report.setString(2, "Approved");
			ResultSet result = report.executeQuery();
			Helpers.TitleScreen();
			System.out.println("Report 2: Approved Aid Quantities by Item");
			while(result.next())
			{
				itemcode = result.getString("itemcode");
				itemname = result.getString("itemname");
				unit = result.getString("unit");
				reqqty = result.getString("requestedTotal");
				apprqty = result.getString("approvedTotal");
				countDistReq = result.getString("COUNT(DISTINCT r.req_no)");
				
				System.out.println("\nItem Code: " + itemcode);
				System.out.println("Item Name: " + itemname);
				System.out.println("Item Unit: " + unit);
				System.out.println("Requested Quantity: "+ reqqty);
				System.out.println("Approved Quantity: " + apprqty);
				System.out.println("Number of Requests: " + countDistReq);
				
			}
			
		} catch (SQLException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}	
		
}


	
	//Create 
	private String getItemName(Scanner scInput)
	{
		boolean hasInputted = false;
		boolean isValidInput = false;
		String newItemName = null;
		while(newItemName == null || !isValidInput)
		{
			if(hasInputted && !isValidInput)
			{
				System.out.println("Item name is too long!");
				hasInputted = false;
			}
			Helpers.TitleScreen();
			System.out.printf("Enter name of item (max of 120 characters, 5 characters minimum) (type -1 to exit): ");
			newItemName = scInput.nextLine();
			hasInputted = true;
			isValidInput = newItemName.length() <= 120 || newItemName.equals("-1");
		}
		System.out.println(newItemName);
		return newItemName;
	}
	
	
	private String getItemCategory(Scanner scInput, String itemCode, String itemName)
	{
		String itemCategory = null;
		boolean hasInputted = false;
		boolean isValidInput = false;
		
		String chosenCategory = null;
		while(!isValidInput)
		{
		
			Helpers.TitleScreen();
			System.out.println("Item Code: " + itemCode);
			System.out.println("Item Name: " + itemName +"\n");
			Helpers.Bar();
			System.out.println("[A] FoodPack");
			System.out.println("[B] Hygiene");
			System.out.println("[C] Bedding");
			System.out.println("[D] Clothing");
			System.out.println("[E] Household");
			System.out.println("[F] Exit");
			Helpers.Bar();
			System.out.printf("Select Item Category (case-sensitive): ");
			if(hasInputted && !isValidInput)
			{
				if(!(chosenCategory.charAt(0) >= 'A' && chosenCategory.charAt(0) <= 'F'))
				{
					System.out.println("Please only type the appropriate letter within the available range!");
				}
				hasInputted = false;
			}
			chosenCategory = scInput.nextLine();
			
			if(chosenCategory.length() == 1)
			{
				hasInputted = true;
				isValidInput = (chosenCategory.charAt(0) >= 'A' && chosenCategory.charAt(0) <= 'F');
			}
			
			
		}
		
		switch(chosenCategory.charAt(0))
		{
			case 'A':
				itemCategory = "FoodPack";
				break;
			case 'B':
				itemCategory = "Hygiene";
				break;
			case 'C':
				itemCategory = "Bedding";
				break;
			case 'D':
				itemCategory = "Clothing";
				break;
			case 'E':
				itemCategory = "Household";
				break;
		}
		return itemCategory;
	}
	
	
	private String getItemUnit(Scanner scInput, String itemCode, String itemName, String itemCategory)
	{
		String itemUnit = null;
		String chosenUnit = null;
		boolean hasInputted = false;
		boolean isValidInput = false;
		boolean duplicateUnit = false;
		int unitNo = 1;
		
		while(!isValidInput)
		{
			Helpers.TitleScreen();
			System.out.println("Item Code: " + itemCode);
			System.out.println("Item Name: " + itemName);
			System.out.println("Item Category: " + itemCategory +"\n");
			Helpers.Bar();
			System.out.println("[A] Pack");
			System.out.println("[B] Kit");
			System.out.println("[C] Piece");
			System.out.println("[D] Set");
			System.out.println("[E] Carton");
			System.out.println("[F] Cancel");
			Helpers.Bar();
			System.out.printf("Select Item Unit (case-sensitive): ");
			if(hasInputted && !isValidInput)
			{
				
				if(!(chosenUnit.charAt(0) >= 'A' && chosenUnit.charAt(0) <= 'F'))
				{
					System.out.println("Please only type the appropriate letter within the available range!");
				}
				hasInputted = false;
			}
			
			chosenUnit = scInput.nextLine();
			
			if(chosenUnit.length() == 1)
			{
				hasInputted = true;
				isValidInput = (chosenUnit.charAt(0) >= 'A' && chosenUnit.charAt(0) <= 'G');
			}
		}
		
		
		switch(chosenUnit.charAt(0))
		{
			case 'A':
				itemUnit = "Pack";
				break;
			case 'B':
				itemUnit = "Kit";
				break;
			case 'C':
				itemUnit = "Piece";
				break;
			case 'D':
				itemUnit = "Set";
				break;
			case 'E':
				itemUnit = "Carton";
				break;
		}
	
		return itemUnit;
	}
	
	
	private String createItemDescription(Scanner scInput, String itemCode, String itemName, String itemCategory, String itemUnit)
	{
		String description = null;
		boolean hasInputted = false;
		boolean isValidInput = false;
		boolean rowExists = true;
		while(rowExists)
		{
			
		
			while(!isValidInput)
			{
				Helpers.TitleScreen();
				System.out.println("Item Code: " + itemCode);
				System.out.println("Item Name: " + itemName);
				System.out.println("Item Category: " + itemCategory);
				System.out.println("Item Unit: " + itemUnit + "\n");
				Helpers.Bar();
				if(hasInputted && !isValidInput)
				{
					System.out.println("Your item description is too long!");
					hasInputted = false;
				}
				System.out.println("Enter Item description (max of 240 characters, type -1 to exit): ");
				description = scInput.nextLine();
				hasInputted = true;
				isValidInput = description.length() <= 240 || (description.equals("-1"));
			}
			
			rowExists = searchRows("SELECT * FROM items where packspec = ?", conn, description);
			
			if(rowExists)
			{
				System.out.println("There already exists an exact description in the database!");
				System.out.println("Press enter to redo the description: ");
				scInput.nextLine();
				isValidInput = false;
				hasInputted = false;
			}
			
		}
		return description;
	}
	
	
	
	private String generateNewItemCode()
	{
		String newItemCode = null;
		String currentItemCode = null;
		try
		{
			PreparedStatement getLastItemCode = conn.prepareStatement("SELECT MAX(itemcode) FROM items");
			ResultSet result = getLastItemCode.executeQuery();
			
			while(result.next())
			{
				currentItemCode = result.getString(1);
			}
			
			
			if(currentItemCode != null)
			{
				
			
				Scanner scParseString = new Scanner(currentItemCode);
				scParseString.useDelimiter("-");
				
				String codeText = scParseString.next();
				int codeNumber = Integer.parseInt(scParseString.next());
				scParseString.close();
					
				codeNumber++;
				newItemCode = codeText +"-0"+Integer.toString(codeNumber);
			}
			else 
			{
				newItemCode = "IT-001";
			}
				
		}
		catch(Exception e)
		{
			e.printStackTrace();
		}
		return newItemCode;
	}
	
	
	private boolean finalize(Scanner scInput, String itemCode, String itemName, String itemCategory, String itemUnit, String description)
	{
		boolean isFinal = false;
		boolean hasInputted = false;
		boolean isValidInput = false;
		String toFinal = null;
		
		while(!isValidInput)
		{
			
			Helpers.TitleScreen();
			System.out.println("Item Code: " + itemCode);
			System.out.println("Item Name: " + itemName);
			System.out.println("Item Category: " + itemCategory);
			System.out.println("Item Unit: " + itemUnit);
			System.out.println("Description:");
			System.out.println(description);
			Helpers.Bar();
			if(hasInputted && !isValidInput)
			{
				System.out.println("Only type y/n (case-sensitive)!");
				hasInputted = false;
			}
			System.out.printf("Is this final? (y/n, case-sensitive): ");
			toFinal = scInput.nextLine();
			
			isValidInput = toFinal.length() == 1 && (toFinal.contains("y") || toFinal.contains("n"));
			hasInputted = true;
		}
		
		if(toFinal.contains("y"))
		{
			isFinal = true;
		}
		return isFinal;
	}
	//End Create
	
	
	
	//Update
	private String chooseCode(Scanner scInput, Connection conn)
	{
		ArrayList<String> itemcodes = new ArrayList<String>();
		String chosenNumber = null;
		String chosenCode = null;
		String line1 = "SELECT itemcode, itemname, category,";
		String line2 = "	   unit, itemstat, regdate, packspec ";
		String line3 = "FROM   items ";
		
		String finalStatement = line1 + line2 + line3;
		
		boolean isValidInput = false;
		boolean hasInputted = false;
		try 
		{
			while(!isValidInput)
			{
				Helpers.TitleScreen();
			
				PreparedStatement statement = conn.prepareStatement(finalStatement);
				ResultSet result = statement.executeQuery();
				System.out.println("Update Item Description");
				while(result.next())
				{
	
					String code = result.getString("itemcode");
					String name = result.getString("itemname");
					String category = result.getString("category");
					String itemState = result.getString("itemstat");
					String date = result.getString("regdate");
					String unit = result.getString("unit");
					String unitDesc = result.getString("packspec");
				
					
					itemcodes.add(code);
					displayItem(code, name, category, itemState, unit, date, unitDesc);
				}
				Helpers.Bar();
				if(hasInputted && !isValidInput)
				{
					if(!itemcodes.contains(chosenCode))
					{
						System.out.println("Item code is not found in the list!");
					}
					else
					{
						System.out.println("Please type -1 if you want to exit");
					}
					
				}
				System.out.println("Select item based on item code number (the number beside IT-, make sure to include leading 0s, type -1 to exit): ");
				System.out.printf("IT-");
				chosenNumber = scInput.nextLine();
				chosenCode = "IT-" + chosenNumber;
				hasInputted = true;
				isValidInput = itemcodes.contains(chosenCode) || chosenCode.equals("-1");
			}
		}
		catch(Exception e) 
		{
			e.printStackTrace();
		}
		return chosenCode;
	}
	
	private String updateDescription(String currentItemCode, Scanner scInput)
	{
		String description = null;
		boolean hasInputted = false;
		boolean isValidInput = false;
		boolean isFinished = false;
		
		while(!isValidInput)
		{
			Helpers.TitleScreen();
			System.out.println("Note: Updating a field here will discontinue the current item and create a new record.");
			Helpers.Bar();
			if(hasInputted && !isValidInput)
			{
				if(description.length() > 240)
				{
					System.out.println("Your description is too long!");
				}
				else
				{
					System.out.println("Please type -1 if you want to cancel!");
				}
			}
			System.out.println("Input Description (maximum of 240 characters, type -1 to cancel): ");
			description = scInput.nextLine();
			hasInputted = true;
			isValidInput = description.length() <= 240 || description.equals("-1");
		}
			
		return description;
	}
	
	
	private void updateItemState(String itemCode, String itemState, Connection conn)
	{
		try {
			PreparedStatement insertItem = conn.prepareStatement("UPDATE items SET itemstat = ? WHERE itemcode = ?");
			
			insertItem.setString(1, itemState);
			insertItem.setString(2, itemCode);
			insertItem.executeUpdate();
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}
	// End update

	private void displayItem(String itemCode, String itemName, String itemCategory, String itemState, String itemUnit, String regdate, String packspec)
	{
		System.out.println("\nItem Code: " + itemCode);
		System.out.println("Item Name: " + itemName);
		System.out.println("Item Category: " + itemCategory);
		System.out.println("Item State: " + itemState);
		System.out.println("Date Registered: " + regdate);
		System.out.println("Item Unit: " + itemUnit);
		System.out.println("Item Description: ");
		System.out.println(packspec);
	}
	
	
	private void createItem(String itemCode, String itemName, String itemCategory, String itemUnit, String regdate, String packspec, Connection conn)
	{
		try
		{
			PreparedStatement insertItem = conn.prepareStatement("INSERT INTO items (itemcode, itemname, category, regdate, unit, packspec) VALUES (?, ?, ?, ?, ?, ?)");
			insertItem.setString(1, itemCode);
			insertItem.setString(2, itemName);
			insertItem.setString(3, itemCategory);
			insertItem.setString(4, regdate);
			insertItem.setString(5, itemUnit);
			insertItem.setString(6, packspec);
			insertItem.executeUpdate();

		}
		catch (Exception e)
		{
			e.printStackTrace();
		}
	}
	
	
	
	// Search
	private String chosenSearchMode(Scanner scInput)
	{
		String chosenSearch = null;
		boolean hasInputted = false;
		boolean isValidInput = false;
		
		while(!isValidInput)
		{
			Helpers.TitleScreen();
			System.out.println("Search Record");
			System.out.println("[A] Item Code");
			System.out.println("[B] Item Description");
			System.out.println("[C] Item Category");
			System.out.println("[D] Item Unit");
			System.out.println("[E] Item State");
			System.out.println("[F] Exit");
			Helpers.Bar();
			if(hasInputted && !isValidInput)
			{
				System.out.println("Only type within the available range!");
				hasInputted = false;
			}
			System.out.printf("Choose the mode to search record on: ");
			chosenSearch = scInput.nextLine();
			
			if(chosenSearch.length() == 1)
			{
				hasInputted = true;
				isValidInput = chosenSearch.charAt(0) >= 'A' && chosenSearch.charAt(0) <= 'F';
			}
		}
		return chosenSearch;
	}
	
	
	private void searchByCode(Connection conn, Scanner scInput)
	{
		String codeNumber = null;
		String typedItemCode = null;
		
		
		boolean isFinished = false;
		
		while(!isFinished)
		{
			Helpers.TitleScreen();
			System.out.println("Search by Item Code");
			Helpers.Bar();
			System.out.println("Enter code (type -1 to go back, make sure to include leading zeros for item code): ");
			System.out.printf("IT-");
			codeNumber = scInput.nextLine();
			typedItemCode = "IT" +"-"+ codeNumber;
			if(codeNumber.equals("-1"))
			{
				System.out.println("foo");
				isFinished = true;
			}
			else 
			{	
				String input = null;
				searchRows("SELECT * FROM items WHERE itemcode = ? ORDER BY category,itemname,itemcode", conn, typedItemCode);
				System.out.println("\nPress enter to go back");
				input = scInput.nextLine();
			}
		}
		
	}
	
	private void searchByDescription(Connection conn, Scanner scInput)
	{
		String inputtedName = null;
		
		boolean isFinished = false;
		
		while(!isFinished)
		{
			Helpers.TitleScreen();
			System.out.println("Search by Item Description");
			Helpers.Bar();
			System.out.println("Input a part of the description (type -1 to go back): ");
			inputtedName = scInput.nextLine();
			if(inputtedName.equals("-1"))
			{
				isFinished = true;
			}
			else
			{
				String param = "%" + inputtedName + "%";
				String input = null;
				searchRows("SELECT * FROM items where packspec LIKE ? ORDER BY category,itemname,itemcode", conn, param);
				System.out.println("\nPress enter to go back");
				input = scInput.nextLine();
			}
		}
	}
	
	private void searchByCategory(Connection conn, Scanner scInput)
	{
		String inputtedCategory = null;
		boolean isFinished = false;
		
		while(!isFinished)
		{
			Helpers.TitleScreen();
			System.out.println("Search by Item Category");
			Helpers.Bar();
			System.out.println("Enter item category (type -1 to go back): ");
			inputtedCategory = scInput.nextLine();
			if(inputtedCategory.equals("-1"))
			{
				isFinished = true;
			}
			else
			{
				String input = null;
				searchRows("SELECT * FROM items where category = ? ORDER BY category,itemname,itemcode", conn, inputtedCategory);
				System.out.println("\nPress enter to go back");
				input = scInput.nextLine();
			}
		}
	}
	
	private void searchByItemUnit(Connection conn, Scanner scInput)
	{
		String inputtedUnit = null;
		boolean isFinished = false;
		
		while(!isFinished)
		{
			Helpers.TitleScreen();
			System.out.println("Search by Item Unit");
			Helpers.Bar();
			System.out.println("Enter item Unit (type -1 to go back): ");
			inputtedUnit = scInput.nextLine();
			if(inputtedUnit.equals("-1"))
			{
				isFinished = true;
			}
			else
			{
				String input = null;
				searchRows("SELECT * FROM items where unit = ?", conn, inputtedUnit);
				System.out.println("\nPress enter to go back");
				input = scInput.nextLine();
			}
		}
	}
	
	private void searchByItemState(Connection conn, Scanner scInput)
	{
		String inputtedState = null;
		boolean isFinished = false;
		
		while(!isFinished)
		{
			Helpers.TitleScreen();
			System.out.println("Search by Item State");
			Helpers.Bar();
			System.out.println("Enter item state (type -1 to go back): ");
			inputtedState = scInput.nextLine();
			if(inputtedState.equals("-1"))
			{
				isFinished = true;
			}
			else
			{
				String input = null;
				searchRows("SELECT * FROM items where itemstat = ?", conn, inputtedState);
				System.out.println("\nPress enter to go back");
				input = scInput.nextLine();
			}
		}
	}
	
	
	private boolean searchRows(String query, Connection conn, String input)
	{
		boolean exists = false;
		String itemCode = null;
		String itemName = null;
		String itemCategory = null;
		String itemStat = null;
		String itemReg = null;
		String itemUnit = null;
		String packSpec = null;
		
		try {
			PreparedStatement searchCode = conn.prepareStatement(query);
			searchCode.setString(1, input);
			ResultSet result = searchCode.executeQuery();
			
			Helpers.TitleScreen();
			while(result.next())
			{
				itemCode = result.getString("itemcode");
				itemName = result.getString("itemname");
				itemCategory = result.getString("category");
				itemStat = result.getString("itemstat");
				itemReg = result.getString("regdate");
				itemUnit = result.getString("unit");
				packSpec = result.getString("packspec");
				
				
				if(itemCode != null)
				{
					exists = true;
					displayItem(itemCode, itemName, itemCategory, itemStat, itemUnit, itemReg, packSpec);
				}
			}
			
			if(itemCode == null)
			{
				System.out.println("Record doesn't exist!");
			}
			Helpers.Bar();
		} catch (SQLException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		return exists;
	}
	
	//End Search
	
	
}


