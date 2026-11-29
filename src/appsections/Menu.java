package appsections;


import java.util.ArrayList;
import java.util.Scanner;
import java.sql.*;
import main.*;
import members.*;
import enumerations.*;

public class Menu {
	
	private void displayMainMenu()
	{
		Helpers.TitleScreen();
		System.out.println("[1] Create Record");
		System.out.println("[2] Search Record");
		System.out.println("[3] Read Record");
		System.out.println("[4] Update Record");
		System.out.println("[5] Delete Record");
		System.out.println("[6] Report Generation");
		System.out.println("[7] Exit");
		Helpers.Bar();
	}
	
	private void RecordsModeDisplay()
	{
		Helpers.TitleScreen();
		System.out.println("[1] items");
		System.out.println("[2] units");
		System.out.println("[3] requests");
		System.out.println("[4] requestlines");
		System.out.println("[5] distriblines");
		System.out.println("[6] distributions");
		System.out.println("[7] Go back");
		Helpers.Bar();
		System.out.printf("Enter choice: ");
		
	}
	
	private int recordsMode(int choiceMode)
	{
		int choiceTable = 0;
		Scanner sc = new Scanner(System.in);
		
		while(choiceMode >= 1 && choiceMode <= 4 && choiceTable != 7)
		{
			RecordsModeDisplay();
			choiceTable = sc.nextInt();
		}
		
		return choiceTable;
	}
	
	public void MainMenu(Connection conn, ArrayList<Member> members)
	{
		int choiceMode = 0;
		int choiceTable = 0;
		
		boolean hasInputted = false;
		boolean isValid = false;
		MODES chosenMode = null;
		Scanner sc = new Scanner(System.in);
		while(choiceMode != 7)
		{
			
			while(!isValid)
			{
				
				displayMainMenu();
				try
				{
					if(hasInputted && !isValid)
					{
						System.out.println("Only enter the value within the available range!");
						hasInputted = false;
					}
					System.out.printf("Enter choice: ");
					choiceMode = sc.nextInt();
					hasInputted = true;
					isValid = choiceMode >= 1 && choiceMode <= 7;
				}
				catch (Exception e)
				{
					System.out.println("Please only type integers!");
					if(sc.hasNext())
					{
						sc.next();
					}
				}
				
			}
			
			hasInputted = false;
			isValid = false;
			
			if(choiceMode >= 1 && choiceMode <= 6)
			{
				
				switch(choiceMode)
				{
					case 1:
						chosenMode = MODES.CREATE;
						CRUDSection.CRUDMode(chosenMode, conn, members);
						break;
					case 2:
						chosenMode = MODES.SEARCH;
						CRUDSection.CRUDMode(chosenMode, conn, members);
						break;
					case 3:
						chosenMode = MODES.READ;
						CRUDSection.CRUDMode(chosenMode, conn, members);
						break;
					case 4:
						chosenMode = MODES.UPDATE;
						CRUDSection.CRUDMode(chosenMode, conn, members);
						break;
					case 5:
						chosenMode = MODES.DELETE;
						CRUDSection.CRUDMode(chosenMode, conn, members);
						break;
					case 6:
						chosenMode = MODES.REPORT;
						ReportSection.ReportSectionMode(conn, members);
						break;
				}
				
			}
			
		}
		

		
	}
	
	
}
