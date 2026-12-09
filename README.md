# Persian Language Learning App

Use the app to read Persian lessons, look up words, and practice with exercises. The Administrator area lets you create and edit lessons. The Learner area lets you read lessons and submit exercises.

## Download and install

The installers are for **64-bit Windows 11**. Java is included in all three installers. Desktop and Server also include MySQL.

1. Sign in to GitHub with an account that has access to this repository.
2. Open the [latest release](https://github.com/moiztariq842/final-iteration/releases/latest) and expand **Assets**.
3. Click the setup file for the version you want. If you are trying the app on your own computer, choose **Desktop Setup**.

| What you want to do | What to download |
| --- | --- |
| Use the whole app on one computer | [Desktop Setup](https://github.com/moiztariq842/final-iteration/releases/latest/download/PersianLearning-Desktop-Setup.exe) |
| Host the app and its database for the distributed demo | [Server Setup](https://github.com/moiztariq842/final-iteration/releases/latest/download/PersianLearning-Server-Setup.exe) |
| Open the app window and connect to the server | [Client Setup](https://github.com/moiztariq842/final-iteration/releases/latest/download/PersianLearning-Client-Setup.exe) |

Open your **Downloads** folder after the file finishes downloading. Double-click the setup file and follow the wizard. Have a Windows administrator account available for installation.

### Desktop on one computer

1. Run **PersianLearning-Desktop-Setup.exe**. Keep the suggested MySQL port, **3307**, unless setup reports that the port is busy.
2. Finish installation. Open the Windows **Start menu**, search for **Persian Learning - Desktop**, and open it.
3. On a fresh install, choose **Administrator** inside the app to add a chapter and exercise. Choose **Learner** to open the chapter and try the exercise.

### Distributed demo on one computer

1. Run **PersianLearning-Server-Setup.exe**. Set the server address to **localhost** and keep the suggested ports and service name.
2. Open **Persian Learning - Server** from the Start menu. Leave the console open once it says **Server ready**.
3. Run **PersianLearning-Client-Setup.exe**. Also use **localhost** as the server address. Open **Persian Learning - Client** from the Start menu.
4. When you finish, type **stop** in the server console and press Enter.

### Distributed demo on two computers

1. Connect both computers to the same classroom network. On the server computer, open **Command Prompt**, type **ipconfig**, and find the **IPv4 Address** under the active Wi-Fi or Ethernet connection. For example, the address might be **192.168.1.20**.
2. Install **Server Setup** on that computer. Enter its IPv4 address as the server address. Keep registry port **1099**, service port **1100**, and service name **PersianLearningService** unless your classroom uses different settings. Select **Allow connections from the classroom LAN** on a Windows Private or Domain network.
3. Open **Persian Learning - Server** and wait for **Server ready**.
4. Install **Client Setup** on the other computer. Enter the same server IP address, registry port, and service name. Open **Persian Learning - Client**.
5. If the client cannot connect, check that the server console is still open, the address is correct, and both computers are on the same classroom network.

## Source code

To download the code, open the repository's green **Code** menu and choose **Download ZIP**. The standalone source is in **src**, the distributed source is in **iteration-4**, and the Windows installer build is in **iteration-5**.

See the [Iteration 5 build and install guide](iteration-5/README.md) for building the three setup files, reinstalling, and running the demo checklist.
