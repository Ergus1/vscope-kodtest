package com.infrasight.kodtest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/**
 * Simple concrete class for JUnit tests with uses {@link TestsSetup} as a
 * foundation for starting/stopping the API server for tests.
 * 
 * You may configure port, api user and api port in {@link TestVariables} if
 * needed.
 */
public class Tests extends TestsSetup {

	/**
	 * Simple example test which asserts that the Kodtest API is up and running.
	 */
	@Test
	public void connectionTest() throws InterruptedException {
		assertTrue(serverUp);
	}

	@Test
	public void assignment1() throws InterruptedException, IOException {
		assertTrue(serverUp);

		AccFinder finder = new AccFinder(TestVariables.API_USER, TestVariables.API_PASSWORD);
		List<Account> veraAccounts = finder.findAccounts("1337");

		assertTrue("Vera should have at least one account", veraAccounts.size() > 0);
		System.out.println("Vera has " + veraAccounts.size() + " accounts:");
		for (Account a : veraAccounts) {
			System.out.println("  id: " + a.id + ", name: " + a.firstName + " " + a.lastName);
		}
	}

	@Test
	public void assignment2() throws InterruptedException, IOException {
		assertTrue(serverUp);

		AccFinder finder = new AccFinder(TestVariables.API_USER, TestVariables.API_PASSWORD);
		List<Relationship> directGroups = finder.findDirectGroups("vera_scope");

		int groupCount = directGroups.size();
		assertEquals(3, groupCount);

		List<String> groupIds = new ArrayList<>();
		for (Relationship r : directGroups) {
			groupIds.add(r.groupId);
		}

		assertTrue(groupIds.contains("grp_köpenhamn"));
		assertTrue(groupIds.contains("grp_malmo"));
		assertTrue(groupIds.contains("grp_itkonsulter"));
	}

	@Test
	public void assignment3() throws InterruptedException, IOException {
		assertTrue(serverUp);

		AccFinder finder = new AccFinder(TestVariables.API_USER, TestVariables.API_PASSWORD);
		List<String> allGroups = finder.findAllGroups("vera_scope");

		assertEquals(9, allGroups.size());
		assertTrue(allGroups.contains("grp_köpenhamn"));
		assertTrue(allGroups.contains("grp_malmo"));
		assertTrue(allGroups.contains("grp_itkonsulter"));
		assertTrue(allGroups.contains("grp_danmark"));
		assertTrue(allGroups.contains("grp_sverige"));
		assertTrue(allGroups.contains("grp_inhyrda"));
		assertTrue(allGroups.contains("grp_chokladfabrik"));
		assertTrue(allGroups.contains("grp_choklad"));
		assertTrue(allGroups.contains("grp_konfektyr"));
	}

	@Test
	public void assignment4() throws InterruptedException, IOException {
		assertTrue(serverUp);

		AccFinder finder = new AccFinder(TestVariables.API_USER, TestVariables.API_PASSWORD);
		List<Account> inhyrdaAccounts = finder.findAccountsInGroup("grp_inhyrda");

		long totalSalary = finder.calculateTotalSalary(inhyrdaAccounts);

		assertEquals(487, inhyrdaAccounts.size());
		assertEquals(19279132L, totalSalary);
	}

	@Test
	public void assignment5() throws InterruptedException, IOException {
		assertTrue(serverUp);

		AccFinder finder = new AccFinder(TestVariables.API_USER, TestVariables.API_PASSWORD);
		List<String> managers = finder.findManagersForSwedishSalespeople();

		assertEquals(8, managers.size());

		assertEquals("acc43", managers.get(0));
		assertEquals("acc62", managers.get(1));
		assertEquals("acc4", managers.get(2));
		assertEquals("acc706", managers.get(3));
		assertEquals("acc808", managers.get(4));
		assertEquals("acc818", managers.get(5));
		assertEquals("acc710", managers.get(6));
		assertEquals("acc802", managers.get(7));
	}
}
