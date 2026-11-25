package appsections;
import java.sql.Connection;
import java.util.*;

import main.*;
import main.Helpers;
import members.*;
import enumerations.*;
public class ReportSection {
	private static void ReportSectionDisplay()
	{
		Helpers.TitleScreen();
		System.out.println("[1] Requesting-Unit Activity");
		System.out.println("[2] Approved Aid Quantities by Item");
		System.out.println("[3] Request Decisions by Community Type and Priority");
		System.out.println("[4] Acknowledged Aid by Item");
		System.out.println("[5] Exit");
		Helpers.Bar();
		
	}
	
	
	public static void ReportSectionMode(Connection conn, ArrayList<Member> members)
	{
		int chosenReport = 0;
		boolean isValid = false;
		boolean hasInputted = false;
		
		MEMBERSINDEX chosenMember = MEMBERSINDEX.MEMBER1;
		Scanner sc = new Scanner(System.in);
		while(!isValid)
		{
			ReportSectionDisplay();
			
			try
			{
				if(hasInputted && !isValid)
				{
					System.out.println("Only enter the value within the available range!");
					hasInputted = false;
				}
				System.out.printf("Enter choice: ");
				chosenReport = sc.nextInt();
				hasInputted = true;
				isValid = chosenReport >= 1 && chosenReport <= 5;
			}
			catch (Exception e)
			{
				System.out.println("Only input integers!");
				sc.next();
			}
		}
		
		switch(chosenReport)
		{
			case 1:
				chosenMember = MEMBERSINDEX.MEMBER1;
				members.get(chosenMember.getVal()).MySQLReport(conn);
				break;
			case 2:
				chosenMember = MEMBERSINDEX.MEMBER2;
				members.get(chosenMember.getVal()).MySQLReport(conn);
				break;
			case 3:
				chosenMember = MEMBERSINDEX.MEMBER3;
				members.get(chosenMember.getVal()).MySQLReport(conn);
				break;
			case 4:
				chosenMember = MEMBERSINDEX.MEMBER4;
				members.get(chosenMember.getVal()).MySQLReport(conn);
				break;
		}
		
	}
}
