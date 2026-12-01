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
					System.out.println(present);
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
		
		try {
			PreparedStatement statement = conn.prepareStatement(finalStatement);
			ResultSet result = statement.executeQuery();
			
			System.out.println("Item Code || Item Name || Item Category || Item State || Registered || Unit || Unit Description\n");
			while(result.next())
			{

				String code = result.getString(1);
				String name = result.getString(2);
				String category = result.getString(3);
				String itemState = result.getString(4);
				String date = result.getString(5);
				String unit = result.getString(6);
				String unitDesc = result.getString(7);
			
				unitDesc = new StringBuilder(unitDesc).insert(unitDesc.indexOf(' '), "\n").toString();
				
				
				System.out.println(code + " || " + name + " || " + category + " || " + itemState 
									+ " || " + date + " || " + unit + " || " + unitDesc + "\n");
			}
		} catch (SQLException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

	@Override
	public void UpdateRecord(Connection conn, int chosenTable) {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void DeleteRecord(Connection conn, int chosenTable) {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void MySQLReport(Connection conn) {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void SearchRecord(Connection conn, int chosenTable) {
		// TODO Auto-generated method stub
		
	}
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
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
			System.out.printf("Enter name of item (max of 120 characters) (type -1 to exit): ");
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
				if(chosenCategory.length() > 1)
				{
					System.out.println("Please type characters only!");
				}
				
				if(!(chosenCategory.charAt(0) >= 'A' && chosenCategory.charAt(0) <= 'F'))
				{
					System.out.println("Please only type the appropriate letter within the available range!");
				}
				hasInputted = false;
			}
			chosenCategory = scInput.nextLine();
			hasInputted = true;
			isValidInput = chosenCategory.length() == 1 && (chosenCategory.charAt(0) >= 'A' && chosenCategory.charAt(0) <= 'F');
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
				if(chosenUnit.length() > 1)
				{
					System.out.println("Please type characters only!");
				}
				
				if(!(chosenUnit.charAt(0) >= 'A' && chosenUnit.charAt(0) <= 'F'))
				{
					System.out.println("Please only type the appropriate letter within the available range!");
				}
				hasInputted = false;
			}
			
			chosenUnit = scInput.nextLine();
			hasInputted = true;
			isValidInput = chosenUnit.length() == 1 && (chosenUnit.charAt(0) >= 'A' && chosenUnit.charAt(0) <= 'G');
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
	
	
	private String formulateUnitString(ArrayList<String> itemUnitsList)
	{
		String itemUnits  = "";
		
		for(int i = 0; i < itemUnitsList.size(); i++)
		{
			String unit = itemUnitsList.get(i);
			itemUnits = itemUnits.concat(unit);
			
			if(i != itemUnitsList.size()-1)
			{
				itemUnits = itemUnits.concat(",");
			}
		}
		return itemUnits;
	}
	private String createItemDescription(Scanner scInput, String itemCode, String itemName, String itemCategory, String itemUnit)
	{
		String description = null;
		boolean hasInputted = false;
		boolean isValidInput = false;
		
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
			
			Scanner scParseString = new Scanner(currentItemCode);
			scParseString.useDelimiter("-");
			
			String codeText = scParseString.next();
			int codeNumber = Integer.parseInt(scParseString.next());
			scParseString.close();
				
			codeNumber++;
			newItemCode = codeText +"-0"+Integer.toString(codeNumber);
				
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
}
