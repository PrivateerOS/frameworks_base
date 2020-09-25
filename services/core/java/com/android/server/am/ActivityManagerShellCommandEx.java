package com.android.server.am;

import android.os.RemoteException;

import java.io.PrintWriter;


class ActivityManagerShellCommandEx extends ActivityManagerShellCommand {

    private static final String TAG = "zhiyuan";

    ActivityManagerShellCommandEx (ActivityManagerService service, boolean dumping) {
        super(service, dumping);
    }

    @Override
    public int onCommand(String cmd) {

        final PrintWriter pw = getOutPrintWriter();
        try {
            switch (cmd) {
                case "log-switch":
                    runLogSwitch(pw);
                    break;
                default:
                    super.onCommand(cmd);
            }
        } catch (RemoteException e) {
            pw.println("Remote exception: " + e);
        }
        return -1;

    }

    private void runLogSwitch(PrintWriter pw) throws RemoteException {
        android.util.Log.d(TAG, "runLogSwitch");

        String first = getNextArgRequired();

        switch (first) {
            case "enable":
                break;
            case "disable":
                break;
            case "save-state":
                break;
            case "reset":
                break;
            case "-h":
                break;
            default:
                pw.println("Invaild args, please input again!")
        }
        pw.println("runLogSwitch");
    }
}