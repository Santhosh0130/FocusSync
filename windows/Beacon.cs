using System.Runtime.InteropServices;
using System.Text;
using Windows.Devices.Bluetooth.Advertisement;
using Windows.Storage.Streams;

// Sends the signal while the screen is on and the user has not paused it
sealed class Beacon : IDisposable
{
    private const ushort CompanyId = 0xFFFF;   // must match the phone app
    private readonly BluetoothLEAdvertisementPublisher publisher = new();
    private readonly DeviceNotifyCallback callback;   // kept so it is not collected
    private readonly IntPtr handle;
    private bool screenOn = true;
    private bool paused;

    public Beacon(string code)
    {
        var writer = new DataWriter();
        writer.WriteBytes(Encoding.ASCII.GetBytes("FB" + code));
        publisher.Advertisement.ManufacturerData.Add(
            new BluetoothLEManufacturerData(CompanyId, writer.DetachBuffer()));

        callback = (_, type, setting) =>
        {
            if (type == 0x8013)   // screen state changed
            {
                screenOn = Marshal.ReadByte(setting, 20) != 0;
                Apply();
            }
            return 0;
        };
        var displayState = new Guid("6fe69556-704a-47a0-8f24-c28d936fda47");
        var parameters = new SubscribeParameters { Callback = callback };
        PowerSettingRegisterNotification(ref displayState, 2, ref parameters, out handle);
        Apply();
    }

    public bool Paused
    {
        get => paused;
        set { paused = value; Apply(); }
    }

    public string Status => publisher.Status.ToString();

    private void Apply()
    {
        try
        {
            var active = publisher.Status is BluetoothLEAdvertisementPublisherStatus.Started
                or BluetoothLEAdvertisementPublisherStatus.Waiting;
            var wanted = screenOn && !paused;

            if (wanted && !active) publisher.Start();
            if (!wanted && active) publisher.Stop();
        }
        catch (Exception)
        {
            // Bluetooth is unavailable; the tray menu shows the status
        }
    }

    public void Dispose()
    {
        PowerSettingUnregisterNotification(handle);
        paused = true;
        Apply();
    }

    [DllImport("powrprof.dll")]
    private static extern uint PowerSettingRegisterNotification(
        ref Guid setting, uint flags, ref SubscribeParameters recipient, out IntPtr handle);

    [DllImport("powrprof.dll")]
    private static extern uint PowerSettingUnregisterNotification(IntPtr handle);

    private delegate uint DeviceNotifyCallback(IntPtr context, uint type, IntPtr setting);

    [StructLayout(LayoutKind.Sequential)]
    private struct SubscribeParameters
    {
        public DeviceNotifyCallback Callback;
        public IntPtr Context;
    }
}