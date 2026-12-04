// Runs in a shell-uid process started by Shizuku, so the console can press the
// treadmill's own controls and do tablet actions without root.
package com.bismanautomations.treadlink.console;

interface IUserService {
    // Shizuku's reserved id to tear the service down.
    void destroy() = 16777114;

    // Run one shell line. Returns "" on success, otherwise a short error.
    String exec(String command) = 1;
}
