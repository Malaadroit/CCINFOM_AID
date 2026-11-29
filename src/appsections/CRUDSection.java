package appsections;

import java.util.ArrayList;
import java.util.Scanner;
import java.sql.Connection;
import main.Helpers;
import members.*;
import enumerations.*;
public class CRUDSection {
	
	private static void CRUDModeDisplay()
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
		
		
	}
	
	private static void CSCrud(MODES ChosenMode, Member member, Connection conn, int chosenTable)
	{
		switch(ChosenMode)
		{
			case CREATE:
				member.CreateRecord(conn, chosenTable);
				break;
			case READ:
				member.ReadRecord(conn, chosenTable);
				break;
			case UPDATE:
				member.UpdateRecord(conn, chosenTable);
				break;
			case SEARCH:
				member.SearchRecord(conn, chosenTable);
				break;
			case DELETE:
				member.DeleteRecord(conn, chosenTable);
				break;
		}
	}
	
	
	public static void CRUDMode(MODES ChosenMode, Connection conn, ArrayList <Member> members)
	{
		int chosenTable = 0;
		boolean hasInputted = false;
		boolean isValid = false;
		
		
		Scanner sc = new Scanner(System.in);
		while(!isValid)
		{
			CRUDModeDisplay();
			
			try
			{
				if(hasInputted && !isValid)
				{
					System.out.println("Only enter the value within the available range!");
					hasInputted = false;
				}
				System.out.printf("Enter choice: ");
				chosenTable = sc.nextInt();
				hasInputted = true;
				isValid = chosenTable >= 1 && chosenTable <= 7;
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
		
		switch(chosenTable)
		{
			case 1:
				CSCrud(ChosenMode, members.get(1), conn, chosenTable);
				break;
			case 2:
				CSCrud(ChosenMode, members.get(0), conn, chosenTable);
				break;
			case 3:
			case 4:
				CSCrud(ChosenMode, members.get(2), conn, chosenTable);
				break;
			case 5:
			case 6:
				CSCrud(ChosenMode, members.get(3), conn, chosenTable);
				break;
			
		}
		
	}
}
