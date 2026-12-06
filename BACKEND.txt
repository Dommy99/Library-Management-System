# Library Management System – Technology Installation and Setup Guide

These instructions explain how to install the required software, set up the database, open the Java project, and run the Library Management System in command line.

**NOTE:** Complete PART 1 before opening the project package.


## PART 1: Install the Required Backend Software

First, extract the provided project ZIP file to a folder on your computer.

I tried to upload my Technology Stack folder, but it was too large.  Please see below for backend install links.

## Required software
| Software                      | Version  | Download                                                                                             |
| ----------------------------- | -------- | ---------------------------------------------------------------------------------------------------- |
|  Apache Maven 3.10.0			|  3.10.0  |	https://archive.apache.org/dist/maven/maven-3/3.10.0/binaries/apache-maven-3.10.0-bin.zip         |
|  Java JDK 21					|  21	   |	https://www.oracle.com/java/technologies/downloads/#java21                                        |
|  SQL Server Express 2025		|  2025	   |	https://www.microsoft.com/en-us/sql-server/sql-server-downloads                                   |
|  SSMS 22						|  2022	   |	https://learn.microsoft.com/en-us/ssms/install/install                                            |
|  Visual Studio Code			|  Latest  |	https://code.visualstudio.com/download                                                            |
|  Microsoft JDBC Driver		|  --	   |	https://learn.microsoft.com/en-us/sql/connect/jdbc/download-microsoft-jdbc-driver-for-sql-server  |

## JDBC Driver
Microsoft JDBC Driver for SQL Server
	- Version used: 13.2.1
	- [Download JDBC Driver 13.2.1](https://learn.microsoft.com/en-us/sql/connect/jdbc/download-microsoft-jdbc-driver-for-sql-server)

## Important Notes
	1. Install Java, Maven, SQL Server Express, SSMS, and VS Code.
	2. Install the Extension Pack for Java and Maven for Java extensions inside VS Code.
	3. Extract the provided backend project ZIP.
	4. Restore the provided SQL Server database backup.
	5. Configure the local SQL Server connection in the project.

One clarification: JDBC is not a separate application. The Microsoft JDBC driver is the downloadable component; Maven will manage it through the project's 'pom.xml'.


### Step 1: Install Java JDK 21

		1. In the required software list above, locate and install JDK 21 (jdk-21.0.12.1_windows-x64_bin).
		2. Complete the installation using the default settings.
		3. Open Command Prompt.
		4. Enter: java -version
		5. Then enter: javac -version

		Both commands should display Java version 21.

### Step 2: Install Visual Studio Code

		1. In the required software list above, locate and install Visual Studio Code (VSCodeUserSetup-x64-1.143.1).
		2. Open Visual Studio Code.
		3. Select the Extensions icon on the left side.
		4. Search for **Extension Pack for Java**.
		5. Install the extension pack.
		6. Search for **Maven for Java**.
		7. Install the extension pack.

### Step 3: Install Apache Maven

		1. In the required software list above, locate and install Apache Maven 3.10.0 (apache-maven-3.10.0-bin).
		2. Extract the downloaded ZIP file to a permanent folder.
		3. Configure the Windows environment variables:
		   - Create a MAVEN_HOME variable pointing to the extracted Maven folder.
		   - Add %MAVEN_HOME%\bin to the system Path.
		4. Open a new Command Prompt window.
		5. Enter: mvn -version

		The command should display the installed Maven version and Java version.

### Step 4: Install SQL Server Express

		1. In the required software list above, locate and install Microsoft SQL Server Express (SQL2025-SSEI-Expr).
		2. Install the SQL Server Database Engine.
		3. Use a named instance called: SQLEXPRESS
		4. Use Windows Authentication.
		5. Complete the installation.
		6. Make sure the SQL Server Express service is running.

### Step 5: Install SQL Server Management Studio (SSMS)

		1. In the required software list above, locate and install SQL Server Management Studio (vs_SSMS).
		2. Open SSMS.
		3. Connect using:
		   - Server type: Database Engine
		   - Server name: COMPUTERNAME\SQLEXPRESS
		   - Authentication: Windows Authentication
		4. Replace 'COMPUTERNAME' with your actual Windows computer name.
			To find your computer name, open Command Prompt and enter: hostname
		5. Select Connect.

### Step 6: Enable TCP/IP for SQL Server

		The Java application connects to SQL Server through JDBC, so TCP/IP must be enabled.

		1. Open SQL Server Configuration Manager.
		2. Expand **SQL Server Network Configuration**.
		3. Select **Protocols for SQLEXPRESS**.
		4. Right-click **TCP/IP** and select Enable.
		5. Restart the SQL Server (SQLEXPRESS) service.


## PART 2: Set Up the Library Management System Project

Once the software installations are complete, download the project package provided by me (Jaimie).

### Step 1: Extract the Project

		1. Download the Library Management System ZIP file.
		2. Extract the ZIP file to a folder on your computer.
		3. Open Visual Studio Code.
		4. Select **File → Open Folder**.
		5. Select the extracted 'library-management-system' folder.

		Important: Open the main project folder containing 'pom.xml', not an individual source-code folder.

### Step 2: Restore the Database

		1. Open SQL Server Management Studio (SSMS).
		2. Connect to your local SQL Server Express instance using Windows Authentication.
		3. Right-click **Databases**.
		4. Select **Restore Database**.
		5. Under Source, select **Device**.
		6. Browse to and select the provided 'LibraryManagementSystem.bak' database backup file.
		7. Confirm the destination database name is: LibraryManagementSystem
		8. Select OK to restore the database.
		9. Confirm that 'LibraryManagementSystem' appears under Databases.
		10. Make sure the Windows account you are using has permission to access the restored database. The account must have the appropriate database access to run the application.

### Step 3: Configure SQL Server Database Access

		After restoring the database, your Windows account needs permission to access it.

		1. Open SQL Server Management Studio.
		2. Connect to your local SQL Server Express instance using Windows Authentication.
		3. Expand **Security → Logins**.
		4. Right-click **Logins** and select **New Login**.
		5. Select **Windows authentication**.
		6. Select your Windows account.
		7. Select **User Mapping** on the left.
		8. Check the box next to 'LibraryManagementSystem'.
		9. Under Database role membership, select the permissions provided by the project administrator.
		10. Select OK to save the changes.

		Your Windows account should now have access to the Library Management System database.

### Step 4: Configure the Java Database Connection

		The application must know which SQL Server instance to connect to.

		1. In Visual Studio Code, open: src/main/java/com/librarymanagement/database/DatabaseConnection.java
		2. Locate the JDBC connection URL.
		3. Update the server/instance name to match your computer.
			For example:
			private static final String URL =
					"jdbc:sqlserver://COMPUTERNAME\\SQLEXPRESS;"
					+ "databaseName=LibraryManagementSystem;"
					+ "integratedSecurity=true;"
					+ "encrypt=true;"
					+ "trustServerCertificate=true;";
		4. Replace 'COMPUTERNAME' with your actual Windows computer name.
		5. Save the file.

		The application uses Windows Authentication, so the Windows account running the application must have permission to access the SQL Server database.

### Step 5: Build the Java Project

		1. In Visual Studio Code, open **Terminal → New Terminal**.
		2. Make sure the terminal is in the main project folder containing 'pom.xml'.  -- THIS IS IMPORTANT!
		3. Run: mvn clean compile
			Maven will download the required Java dependencies, including the SQL Server JDBC driver and password-hashing library.
		4. Wait for the build to finish.
		5. Confirm that the output displays: BUILD SUCCESS

### Step 6: Generate the Dependency Classpath

		In the same terminal, run: mvn dependency:build-classpath "-Dmdep.outputFile=target/classpath.txt"

		This creates the dependency classpath file needed to launch the application.

### Step 7: Run the Application

		Before running the command below, make sure the project's native folder is still present in the main project directory. This folder contains the Windows Authentication DLL required for the Java application to connect to SQL Server. Do not move or rename this folder.
		
		In the same terminal, run: java "-Djava.library.path=$PWD\native" -cp "target\classes;$(Get-Content target/classpath.txt -Raw)" com.librarymanagement.Main

		The Library Management System should launch in the terminal.

		You can now interact with the backend application using the available menu options.


## Troubleshooting

		- **Java not recognized:** Verify that JDK 21 is installed and configured in the Windows environment variables.
		- **Maven not recognized:** Verify that Maven's 'bin' folder is included in the Windows 'Path'.
		- **Database connection error:** Verify the SQL Server instance name, database name, TCP/IP configuration, and Windows account permissions.
		- **Missing JDBC driver:** Run the Maven build again and check that 'pom.xml' is present.
		- **Windows Authentication DLL error:** Make sure the project's 'native' folder was included in the ZIP and has not been moved or renamed.
		- **Database not found:** Verify that the database backup was successfully restored and that the database is named 'LibraryManagementSystem'.

**NOTE:** These instructions cover the Java backend and SQL Server database. Additional instructions will be provided for the web interface when it is integrated.
