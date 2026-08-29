using System;
using System.Diagnostics;
using System.IO;
using System.Net;
using System.Security.Cryptography;
using System.Threading;
using System.Windows.Forms;

internal static class WindowsLauncher
{
    private const int Port = 18088;
    [STAThread]
    private static void Main()
    {
        var root = AppDomain.CurrentDomain.BaseDirectory;
        var java = Path.Combine(root, "runtime", "bin", "java.exe");
        var jar = Path.Combine(root, "app.jar");
        var log = Path.Combine(root, "data", "startup.log");
        Directory.CreateDirectory(Path.Combine(root, "data"));

        if (!File.Exists(java) || !File.Exists(jar))
        {
            MessageBox.Show("Runtime files are incomplete. Please reinstall the runnable package.", "Medical Referral", MessageBoxButtons.OK, MessageBoxIcon.Error);
            return;
        }

        if (!IsReady())
        {
            var masterKey = LoadOrCreateMasterKey(root);
            var start = new ProcessStartInfo
            {
                FileName = java,
                Arguments = "-jar app.jar --server.port=" + Port,
                WorkingDirectory = root,
                UseShellExecute = false,
                CreateNoWindow = true,
                RedirectStandardOutput = true,
                RedirectStandardError = true
            };
            start.EnvironmentVariables["MEDICAL_MASTER_KEY"] = masterKey;
            var process = Process.Start(start);
            var writer = TextWriter.Synchronized(new StreamWriter(log, true) { AutoFlush = true });
            process.OutputDataReceived += (sender, args) => { if (args.Data != null) writer.WriteLine(args.Data); };
            process.ErrorDataReceived += (sender, args) => { if (args.Data != null) writer.WriteLine(args.Data); };
            process.BeginOutputReadLine();
            process.BeginErrorReadLine();
        }

        for (var attempt = 0; attempt < 45; attempt++)
        {
            if (IsReady())
            {
                Process.Start(new ProcessStartInfo("http://localhost:" + Port) { UseShellExecute = true });
                return;
            }
            Thread.Sleep(1000);
        }

        MessageBox.Show("Service startup timed out. Check data\\startup.log for details.", "Medical Referral", MessageBoxButtons.OK, MessageBoxIcon.Error);
    }

    private static bool IsReady()
    {
        try
        {
            var request = (HttpWebRequest)WebRequest.Create("http://127.0.0.1:" + Port + "/");
            request.Timeout = 800;
            request.AllowAutoRedirect = false;
            using (var response = (HttpWebResponse)request.GetResponse())
                return (int)response.StatusCode >= 200 && (int)response.StatusCode < 500;
        }
        catch { return false; }
    }

    private static string LoadOrCreateMasterKey(string root)
    {
        var keyPath = Path.Combine(root, "data", "demo-master-key");
        if (File.Exists(keyPath))
        {
            var existing = File.ReadAllText(keyPath).Trim();
            if (existing.Length >= 32) return existing;
        }

        var bytes = new byte[32];
        using (var random = new RNGCryptoServiceProvider())
            random.GetBytes(bytes);
        var generated = Convert.ToBase64String(bytes);
        File.WriteAllText(keyPath, generated);
        try { File.SetAttributes(keyPath, FileAttributes.Hidden); } catch { }
        return generated;
    }
}
