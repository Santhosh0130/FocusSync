static class Program
{
    [STAThread]
    static void Main()
    {
        // Allow only one copy to run
        using var mutex = new Mutex(true, "FocusBeacon", out var isFirst);
        if (!isFirst) return;

        var code = LoadOrCreateCode();
        using var beacon = new Beacon(code);
        using var tray = new NotifyIcon
        {
            Icon = SystemIcons.Shield,
            Text = $"Focus Beacon - {code}",
            ContextMenuStrip = BuildMenu(beacon, code),
            Visible = true
        };
        tray.ShowBalloonTip(5000, "Focus Beacon is running",
            $"Your laptop code: {code}", ToolTipIcon.Info);

        Application.Run();
    }

    static ContextMenuStrip BuildMenu(Beacon beacon, string code)
    {
        var menu = new ContextMenuStrip();
        var status = new ToolStripMenuItem { Enabled = false };
        var pause = new ToolStripMenuItem("Pause signal") { CheckOnClick = true };
        pause.CheckedChanged += (_, _) => beacon.Paused = pause.Checked;

        menu.Items.Add(status);
        menu.Items.Add($"Copy code: {code}", null, (_, _) => Clipboard.SetText(code));
        menu.Items.Add(pause);
        menu.Items.Add(new ToolStripSeparator());
        menu.Items.Add("Exit", null, (_, _) => Application.Exit());
        menu.Opening += (_, _) => status.Text = $"Signal: {beacon.Status}";
        return menu;
    }

    static string LoadOrCreateCode()
    {
        var folder = Path.Combine(
            Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "FocusBeacon");
        var file = Path.Combine(folder, "code.txt");
        if (File.Exists(file)) return File.ReadAllText(file).Trim();

        const string letters = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        var code = new string(Random.Shared.GetItems<char>(letters, 6));
        Directory.CreateDirectory(folder);
        File.WriteAllText(file, code);
        return code;
    }
}