package co.jinear.core.model.mcp.schema;

import lombok.experimental.UtilityClass;

@UtilityClass
public class McpMentionDescriptions {

    public static final String MENTION_HTML = "<span data-type=\"mention\" data-account-id=\"ACCOUNT_ID\">@username</span>";
    public static final String WRITE_MENTION = " To mention a person, write " + MENTION_HTML + " with the account id from list_workspace_members. A plain @username is only text.";
    public static final String WRITE_MENTION_AND_NOTIFY = WRITE_MENTION + " Each new mention notifies the person if they can open the task.";
    public static final String WRITE_MENTION_IN_NOTE = WRITE_MENTION + " Each new mention notifies the person if they can open the note, after the note has no edits for about two minutes. In a note with no notebook, it notifies after the note moves to a notebook.";
    public static final String READ_MENTION = " A mention of a person is " + MENTION_HTML + ". The username is the one at the time of the mention; the account id always identifies the person.";
}
