using BepInEx;
using BepInEx.Unity.IL2CPP;

namespace TabsProbe;

/// <summary>
///     Harmless test plugin. It only writes log lines, so it proves that BepInEx discovered, loaded and ran a plugin
///     inside TABS. It touches no game types and does not patch anything.
/// </summary>
[BepInPlugin(ProbeInfo.Guid, ProbeInfo.Name, ProbeInfo.Version)]
public sealed class TabsProbePlugin : BasePlugin
{
    public override void Load()
    {
        Log.LogMessage($"{ProbeInfo.Name} {ProbeInfo.Version} loaded");
        Log.LogInfo($"Runtime: {System.Runtime.InteropServices.RuntimeInformation.FrameworkDescription}");
        Log.LogInfo($"Game binary: {Paths.ExecutablePath}");
        Log.LogInfo($"Game data path: {Paths.GameDataPath}");
        Log.LogInfo($"Plugin path: {Paths.PluginPath}");
        Log.LogInfo($"Config path: {Paths.ConfigPath}");
    }
}

internal static class ProbeInfo
{
    public const string Guid = "tabs.android.probe";
    public const string Name = "TabsProbe";
    public const string Version = "0.1.0";
}
