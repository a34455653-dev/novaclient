package nova;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;

/** /se hello  -  sends a message to everyone with your group code, on any server. */
public class SeCommand extends CommandBase {
    @Override
    public String getCommandName() {
        return "se";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/se <message>";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        StringBuilder text = new StringBuilder();
        for (String word : args) text.append(word).append(' ');
        Sync.say("", text.toString());
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return true;
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }
}
