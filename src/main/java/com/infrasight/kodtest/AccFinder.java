package com.infrasight.kodtest;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Map;
import java.util.HashMap;

public class AccFinder {

    private static final String BASE_URL = "http://localhost:8080/api";
    private final String user;
    private final String password;

    public AccFinder(String user, String password) {
        this.user = user;
        this.password = password;
    }

    // ------------------------Uppgift 1--------------------------------

    // "objectType":"Account","id":"vera_scope","active":true,"computer":true,"age":39,"employedSince":1685599200,"foodPreference":"Matfabriken","lastName":"Scope",
    // "phone":"+4608934978","phoneType":"HTC Desir
    // e","salaryCurrency":"SEK","computerModel":"HP
    // ZBook","firstName":"Vera","employeeId":"1337","salary":50000}

    public String authenticate() throws IOException {
        HttpURLConnection con = (HttpURLConnection) URI.create(BASE_URL + "/auth").toURL().openConnection();
        con.setRequestMethod("POST");
        con.setRequestProperty("Content-Type", "application/json");
        con.setDoOutput(true);

        String body = "{\"user\":\"" + user + "\",\"password\":\"" + password + "\"}";
        try (OutputStream os = con.getOutputStream()) {
            os.write(body.getBytes());
        }

        if (con.getResponseCode() != 200) {
            throw new IOException("Authentication failed: HTTP " + con.getResponseCode());
        }

        try (InputStream is = con.getInputStream()) {
            String response = new String(is.readAllBytes());
            return response.replaceAll(".*\"token\"\\s*:\\s*\"([^\"]+)\".*", "$1");
        }
    }

    public List<Account> getAccounts(String token) throws IOException, InterruptedException {
        List<Account> allAccounts = new ArrayList<>();
        int skip = 0;
        int take = 25;
        int total = Integer.MAX_VALUE;

        while (skip < total) {
            HttpURLConnection con = (HttpURLConnection) URI.create(
                    BASE_URL + "/accounts?skip=" + skip + "&take=" + take).toURL().openConnection();
            con.setRequestMethod("GET");
            con.setRequestProperty("Authorization", "Bearer " + token);

            int status = con.getResponseCode();
            if (status == 429) {
                Thread.sleep(500);
                continue;
            }
            if (status != 200)
                throw new IOException("Failed to fetch accounts: HTTP " + status);

            String contentRange = con.getHeaderField("Content-Range");
            // contentRange format: "items X-Y/TOTAL"
            total = Integer.parseInt(contentRange.split("/")[1]);

            try (InputStream is = con.getInputStream()) {
                allAccounts.addAll(parseAccounts(new String(is.readAllBytes())));
            }

            skip += take;
        }

        return allAccounts;
    }

    private List<Account> parseAccounts(String json) {
        List<Account> accounts = new ArrayList<>();
        json = json.trim();
        if (json.equals("[]"))
            return accounts;
        json = json.substring(1, json.length() - 1); // ta bort [ och ]

        String[] objects = json.split("\\},\\{");
        for (String obj : objects) {
            Account account = new Account();
            account.id = extractField(obj, "id");
            account.employeeId = extractField(obj, "employeeId");
            account.firstName = extractField(obj, "firstName");
            account.lastName = extractField(obj, "lastName");
            account.active = "true".equals(extractField(obj, "active"));
            account.salary = parseLong(extractField(obj, "salary"));
            account.salaryCurrency = extractField(obj, "salaryCurrency");
            account.employedSince = parseLong(extractField(obj, "employedSince"));
            accounts.add(account);

        }
        return accounts;
    }

    private String extractField(String json, String field) {
        String key = "\"" + field + "\":";
        int keyIndex = -1;
        int searchFrom = 0;

        while (true) {
            int found = json.indexOf(key, searchFrom);
            if (found == -1)
                return null;
            // Verifiera att det är exakt fältnamnet - tecknet före " ska vara , eller {
            char before = found > 0 ? json.charAt(found - 1) : '{';
            if (before == ',' || before == '{') {
                keyIndex = found;
                break;
            }
            searchFrom = found + 1;
        }

        int valueStart = keyIndex + key.length();
        if (json.startsWith("null", valueStart))
            return null;

        boolean isStringValue = json.charAt(valueStart) == '"';
        if (isStringValue) {
            int contentStart = valueStart + 1;
            int contentEnd = json.indexOf("\"", contentStart);
            if (contentEnd == -1)
                return null;
            return json.substring(contentStart, contentEnd);
        } else {
            int contentEnd = json.indexOf(",", valueStart);
            if (contentEnd == -1)
                contentEnd = json.indexOf("}", valueStart);
            if (contentEnd == -1)
                contentEnd = json.length();
            return json.substring(valueStart, contentEnd).trim();
        }
    }

    private long parseLong(String value) {
        if (value == null)
            return 0;
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public List<Account> findAccounts(String nbr) throws IOException, InterruptedException {
        String token = authenticate();
        List<Account> accounts = getAccounts(token);
        List<Account> specificAccounts = new ArrayList<>();
        for (Account account : accounts) {
            if (nbr.equals(account.employeeId)) {
                specificAccounts.add(account);
            }
        }
        return specificAccounts;
    }

    // ------------------------Uppgift 2--------------------------------

    // [{"objectType":"GroupMember","id":"groupmember-grp_malmo-acc130","memberId":"acc130","groupId":"grp_malmo"}
    public List<Relationship> getRelationships(String token) throws IOException, InterruptedException {
        List<Relationship> allRelationships = new ArrayList<>();
        int skip = 0;
        int take = 50;
        int total = Integer.MAX_VALUE;

        while (skip < total) {
            HttpURLConnection con = (HttpURLConnection) URI.create(
                    BASE_URL + "/relationships?skip=" + skip + "&take=" + take).toURL().openConnection();
            con.setRequestMethod("GET");
            con.setRequestProperty("Authorization", "Bearer " + token);

            int status = con.getResponseCode();
            if (status == 429) {
                Thread.sleep(500);
                continue;
            }
            if (status != 200)
                throw new IOException("Failed to fetch relationships: HTTP " + status);

            String contentRange = con.getHeaderField("Content-Range");
            total = Integer.parseInt(contentRange.split("/")[1]);

            try (InputStream is = con.getInputStream()) {
                allRelationships.addAll(parseRelationships(new String(is.readAllBytes())));
            }

            skip += take;
        }

        return allRelationships;
    }

    private List<Relationship> parseRelationships(String json) {
        List<Relationship> relationships = new ArrayList<>();
        json = json.trim();
        if (json.equals("[]"))
            return relationships;
        json = json.substring(1, json.length() - 1);

        String[] objects = json.split("\\},\\{");
        for (String obj : objects) {
            Relationship r = new Relationship();
            r.id = extractField(obj, "id");
            r.objectType = extractField(obj, "objectType");
            r.groupId = extractField(obj, "groupId");
            r.memberId = extractField(obj, "memberId");
            r.accountId = extractField(obj, "accountId");
            r.managedId = extractField(obj, "managedId");
            relationships.add(r);
        }
        return relationships;
    }

    // [{"objectType":"GroupMember","id":"groupmember-grp_köpenhamn-vera_scope","memberId":"vera_scope","groupId":"grp_köpenhamn"},
    // {"objectType":"GroupMember","id":"groupmember-grp_malmo-vera_scope","memberId":"vera_scope","groupId":"grp_malmo"},
    // {"objectType":"GroupMember","id":"groupmember-grp_itkonsulter-vera_scope","memberId":"vera_scope","groupId":"grp_itkonsulter"}]

    public List<Relationship> findDirectGroups(String accountId) throws IOException, InterruptedException {
        String token = authenticate();
        List<Relationship> allRelationships = getRelationships(token);
        List<Relationship> directGroups = new ArrayList<>();

        for (Relationship r : allRelationships) {
            if ("GroupMember".equals(r.objectType) && accountId.equals(r.memberId)) {
                directGroups.add(r);
            }
        }

        return directGroups;
    }

    // ------------------------Uppgift 3--------------------------------

    public List<String> findAllGroups(String accountId) throws IOException, InterruptedException {
        String token = authenticate();
        List<Relationship> allRelationships = getRelationships(token);

        List<String> allGroupIds = new ArrayList<>();
        Queue<String> toProcess = new LinkedList<>();

        for (Relationship r : allRelationships) {
            if ("GroupMember".equals(r.objectType) && accountId.equals(r.memberId)) {
                toProcess.add(r.groupId);
            }
        }

        while (!toProcess.isEmpty()) {
            String currentId = toProcess.poll();
            if (allGroupIds.contains(currentId))
                continue;
            allGroupIds.add(currentId);

            for (Relationship r : allRelationships) {
                if ("GroupMember".equals(r.objectType) && currentId.equals(r.memberId)) {
                    if (!allGroupIds.contains(r.groupId)) {
                        toProcess.add(r.groupId);
                    }
                }
            }
        }

        return allGroupIds;
    }

    // ------------------------Uppgift 4--------------------------------

    // [{"objectType":"GroupMember","id":"groupmember-grp_inhyrda-acc390","memberId":"acc390","groupId":"grp_inhyrda"},
    // {"objectType":"GroupMember","id":"groupmember-grp_inhyrda-acc399","memberId":"acc399","groupId":"grp_inhyrda"}
    public List<Account> findAccountsInGroup(String groupId) throws IOException, InterruptedException {
        String token = authenticate();
        List<Relationship> allRelationships = getRelationships(token);
        List<Account> allAccounts = getAccounts(token);

        List<String> memberIds = new ArrayList<>();
        Queue<String> toProcess = new LinkedList<>();
        toProcess.add(groupId);

        List<String> processedGroups = new ArrayList<>();

        while (!toProcess.isEmpty()) {
            String currentId = toProcess.poll();
            if (processedGroups.contains(currentId))
                continue;
            processedGroups.add(currentId);

            for (Relationship r : allRelationships) {
                if ("GroupMember".equals(r.objectType) && currentId.equals(r.groupId)) {
                    if (!memberIds.contains(r.memberId)) {
                        memberIds.add(r.memberId);
                    }
                    toProcess.add(r.memberId);
                }
            }
        }

        List<Account> members = new ArrayList<>();
        for (Account account : allAccounts) {
            if (memberIds.contains(account.id)) {
                members.add(account);
            }
        }

        return members;
    }

    public long calculateTotalSalary(List<Account> accounts) {
        long totalSalary = 0;
        for (Account a : accounts) {
            totalSalary += a.salary;
        }
        return totalSalary;
    }

    // ------------------------Uppgift 5--------------------------------

    // {"objectType":"GroupMember","id":"groupmember-grp_saljare-acc479","memberId":"acc479","groupId":"grp_saljare"}

    private List<String> getAllMemberIds(String groupId, List<Relationship> allRelationships) {
        List<String> memberIds = new ArrayList<>();
        Queue<String> toProcess = new LinkedList<>();
        List<String> processedGroups = new ArrayList<>();
        toProcess.add(groupId);

        while (!toProcess.isEmpty()) {
            String currentId = toProcess.poll();
            if (processedGroups.contains(currentId))
                continue;
            processedGroups.add(currentId);

            for (Relationship r : allRelationships) {
                if ("GroupMember".equals(r.objectType) && currentId.equals(r.groupId)) {
                    if (!memberIds.contains(r.memberId)) {
                        memberIds.add(r.memberId);
                    }
                    toProcess.add(r.memberId);
                }
            }
        }
        return memberIds;
    }

    // {"objectType":"ManagerFor","id":"managerfor-acc983-acc973","accountId":"acc983","managedId":"acc973"}

    public List<String> findManagersForSwedishSalespeople() throws IOException, InterruptedException {
        String token = authenticate();
        List<Account> allAccounts = getAccounts(token);
        List<Relationship> allRelationships = getRelationships(token);

        long from = 1546300800L; // 2019-01-01
        long to = 1672444800L; // 2022-12-31

        List<String> swedenIds = getAllMemberIds("grp_sverige", allRelationships);
        List<String> saljaIds = getAllMemberIds("grp_saljare", allRelationships);

        List<String> swedishSalespeopleIds = new ArrayList<>();
        for (Account a : allAccounts) {
            if (swedenIds.contains(a.id) &&
                    saljaIds.contains(a.id) &&
                    a.employedSince >= from &&
                    a.employedSince <= to) {
                swedishSalespeopleIds.add(a.id);
            }
        }

        Map<String, Integer> managerCount = new HashMap<>();
        for (Relationship r : allRelationships) {
            if ("ManagerFor".equals(r.objectType) && swedishSalespeopleIds.contains(r.managedId)) {
                managerCount.put(r.accountId, managerCount.getOrDefault(r.accountId, 0) + 1);
            }
        }

        List<String> sortedManagers = new ArrayList<>(managerCount.keySet());
        sortedManagers.sort((a, b) -> managerCount.get(b) - managerCount.get(a));
        return sortedManagers;
    }

}
