import {enUS} from "date-fns/locale/en-US";
import {tr} from "date-fns/locale/tr";

const translations = {
    hi: {
        en: "hi",
        tr: "selam"
    },
    locale: {
        en: "1",
        tr: "0"
    },
    localeType: {
        en: "EN",
        tr: "TR"
    },
    dateFnsLocale: {
        en: enUS,
        tr: tr
    },
    dateFormat: {
        en: "MM.dd.yyyy",
        tr: "dd.MM.yyyy"
    },
    dateFormatShortMonthReadable: {
        en: "LLL dd,yyyy",
        tr: "LLL dd,yyyy"
    },
    dateTimeFormat: {
        en: "MM.dd.yyyy hh:mm aaa",
        tr: "dd.MM.yyyy  HH:mm"
    },
    timeFormat: {
        en: "hh:mm aaa",
        tr: "HH:mm"
    },
    timeFormatShort: {
        en: "hh aaa",
        tr: "HH"
    },
    continue: {
        en: "Continue",
        tr: "Devam"
    },
    cancel: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    genericError: {
        en: "An error has occurred please try again later",
        tr: "Bir hata oluştu. Lütfen daha sonra tekrar deneyin"
    },
    genericSuccess: {
        en: "Success",
        tr: "İşlem Başarılı"
    },
    notYetAvailable: {
        en: "Not yet available",
        tr: "Henüz aktif değil"
    },
    loginScreenTitle: {
        en: "Login",
        tr: "Giriş Yap"
    },
    loginScreenText: {
        en: "Please enter your email address",
        tr: "Lütfen e-posta adresinizi girin"
    },
    loginScreenEmailPlaceholder: {
        en: "cagdas@example.com",
        tr: "cagdas@example.com"
    },
    loginScreenCodePlaceholder: {
        en: "Your Code",
        tr: "Onay Kodun"
    },
    loginScreenCodeText: {
        en: "Please enter the code we sent you",
        tr: "Lütfen e-posta adresine gönderdiğimiz kodu gir"
    },
    loginScreenEmailSubText: {
        en: "Please provide a valid email address. We will send you a verification token.",
        tr: "Geçerli bir e-posta adresi girdiğinden emin ol. Onay kodu içeren bir e-posta alacaksın."
    },
    loginScreenCodeSubText: {
        en: "You should receive an email with neccessery info soon. Don’t forget to check your <b>Spam</b>, <b>Social</b> or <b>Promotions</b> folders!",
        tr: "Kısa bir süre içerisinde giriş bilgilerini içeren bir e-posta alacaksın. <b>Spam</b>, <b>Sosyal</b> veya <b>Promosyonlar</b> klasörlerini kontrol etmeyi unutma!"
    },
    loginScreenEmailSendCode: {
        en: "Send verification Code",
        tr: "Onay Kodu Gönder"
    },
    loginScreenCodeCancel: {
        en: "Request a new code",
        tr: "Yeni bir kod talep et"
    },
    loginScreenInvalidMailToast: {
        en: "Please provide a valid email address",
        tr: "Lütfen geçerli bir e-posta adresi girin"
    },
    loginScreenResendWait: {
        en: "Please wait ${timeout} seconds to resend an another code.",
        tr: "Yeni bir kod için lütfen ${timeout} saniye daha bekleyin."
    },
    loginButtonLabel: {
        en: "Login",
        tr: "Giriş Yap"
    },
    logoutButtonLabel: {
        en: "Logout",
        tr: "Çıkış"
    },
    welcomeBackLabel: {
        en: "Welcome back, ${username}",
        tr: "Hoşgeldin, ${username}"
    },
    notFoundModalReturnHomeButtonLabel: {
        en: "Return Home",
        tr: "Anasayfaya Dön"
    },
    notFoundModalTitle: {
        en: "Not Found",
        tr: "Bulunamadı"
    },
    loginWithEmailFormTitle: {
        en: "Sign in",
        tr: "Giriş Yap"
    },
    loginWithEmailFormSubTitle: {
        en: "Don't you have an account?",
        tr: "Hesabınız yok mu?"
    },
    loginWithEmailFormTitleLink: {
        en: "Sign up for a new account",
        tr: "Yeni bir üyelik oluştur"
    },
    loginWithEmailEmailLabel: {
        en: "Email",
        tr: "Email"
    },
    loginWithEmailPasswordLabel: {
        en: "Password",
        tr: "Şifre"
    },
    forgotPasswordLinkLabel: {
        en: "Forgot password?",
        tr: "Şifremi unuttum"
    },
    loginWithEmailLoginButtonLabel: {
        en: "Login",
        tr: "Giriş Yap"
    },
    forgotPasswordScreenBackToLogin: {
        en: "Back to Login",
        tr: "Giriş Yapmaya Dön"
    },
    or: {
        en: "or",
        tr: "veya"
    },
    loginWith2FaMail: {
        en: "Login With Email Verification",
        tr: "Email Doğrulamasıyla Giriş Yap"
    },
    loginSuccessToast: {
        en: "Login success",
        tr: "Giriş Başarılı"
    },
    loginErrorToast: {
        en: "Login failed",
        tr: "Giriş başarısız"
    },
    registerWithMailFormTitle: {
        en: "Sign Up",
        tr: "Kayıt ol"
    },
    registerWithMailFormSubTitle: {
        en: "Already have an account?",
        tr: "Hesabınız var mı?"
    },
    registerWithMailFormSubTitleLinkLabel: {
        en: "Sign in",
        tr: "Giriş yap"
    },
    registerWithEmailEmailLabel: {
        en: "Email",
        tr: "Email"
    },
    registerWithEmailPasswordLabel: {
        en: "Password",
        tr: "Şifre"
    },
    registerWithEmailPasswordConfirmLabel: {
        en: "Password Confirmation",
        tr: "Şifre Doğrulama"
    },
    registerWithEmailPasswordRegisterLabel: {
        en: "Register",
        tr: "Kayıt Ol"
    },
    registerPrivacyPolicyText: {
        en: "By registering, you agree to the processing of your personal data by this platform as described in the",
        tr: "Kayıt olarak kişisel verilerinizin bu platform tarafından gizlilik sözleşmesi çerçevesinde işlenmesini kabul etmiş olursunuz."
    },
    privacyPolicy: {
        en: "Privacy Policy",
        tr: "Gizlilik Sözleşmesi"
    },
    registerWithEmailAgreeTerms: {
        en: "I've read and agree to the",
        tr: "Kullanıcı sözleşmesini onaylıyorum"
    },
    terms: {
        en: "Terms of Service",
        tr: "Kullanıcı Sözleşmesi"
    },
    registerWithEmailPasswordsNotMatch: {
        en: "Passwords does not match!",
        tr: "Girilen şifreler birbiri ile aynı değil!"
    },
    registerWithEmailIsSuccessfull: {
        en: "Successfully registered.",
        tr: "Başarıyla kayıt oldunuz."
    },
    confirmEmailCodeModalTitle: {
        en: "Confirm your email",
        tr: "Emailinizi doğrulayın"
    },
    confirmEmailCodeModalText: {
        en: "Type the 6-digit code from the confirmation mail we sent to ${email}. Look in your spam folder too. If you have no code, send it again.",
        tr: "${email} adresine gönderdiğimiz doğrulama mailindeki 6 haneli kodu girin. Spam klasörünüze de bakın. Kodunuz yoksa tekrar gönderin."
    },
    confirmEmailCodeModalResendButton: {
        en: "Send the code again",
        tr: "Kodu tekrar gönder"
    },
    confirmEmailCodeModalResendSuccess: {
        en: "We sent the code.",
        tr: "Kodu gönderdik."
    },
    confirmEmailCodeModalSuccess: {
        en: "Email confirmed.",
        tr: "Email doğrulandı."
    },
    forgotPasswordFormTitle: {
        en: "Reset your password",
        tr: "Şifreni sıfırla"
    },
    forgotPasswordEmailLabel: {
        en: "Email",
        tr: "Email"
    },
    forgotPasswordFormResetButton: {
        en: "Reset password",
        tr: "Şifreni Sıfırla"
    },
    forgotPasswordInitializeSuccess: {
        en: "We've successfuly received your request. Please check your email to reset your password.",
        tr: "İsteğini başarıyla aldık. Lüften email adresini kontrol et."
    },
    engageCompletePasswordResetErrorTitle: {
        en: "Complete password reset has failed!",
        tr: "Şifre sıfırlama başarısız!"
    },
    engageCompletePasswordResetErrorText: {
        en: "Your request might be timed out. Please go to forgot password page and resend confirmation mail.",
        tr: "İsteğiniz zaman aşımına uğramış olabilir. Lütfen şifremi unuttum sayfasına geri dönün ve yeni bir onay maili isteğinde bulunun."
    },
    engageCompletePasswordResetSuccessTitle: {
        en: "Your password successfully reset",
        tr: "Şifreniz başarıyla sıfırlandı"
    },
    engageCompletePasswordResetSuccessText: {
        en: "Your new password has sent your email. Please change it on your first login.",
        tr: "Yeni şifreniz email adresinize gönderildi. Lütfen ilk girişinizde şifrenizi değiştirin"
    },
    engageCompletePasswordResetLoginPage: {
        en: "Login",
        tr: "Giriş Yap"
    },
    engageCompletePasswordResetForgotPasswordPage: {
        en: "Re-send Forgot Password Mail",
        tr: "Şifremi Unuttum Mailimi Tekrar Gönder "
    },
    floatingMenuBarHome: {
        en: "Home",
        tr: "Anasayfa"
    },
    floatingMenuBarAccount: {
        en: "Account",
        tr: "Hesap"
    },
    accountPageTab_AccountInfo: {
        en: "Account Info",
        tr: "Hesap Bilgilerin"
    },
    accountPageTab_Team: {
        en: "Team",
        tr: "Ekip"
    },
    accountTabPersonalInfoTitle: {
        en: "Personal Info",
        tr: "Kişisel Bilgiler"
    },
    accountTabEmail: {
        en: "Email",
        tr: "Email"
    },
    accountTabUsername: {
        en: "Username",
        tr: "Kullanıcı Adı"
    },
    accountTabChangePasswordTitle: {
        en: "Change Password",
        tr: "Şifreni Değiştir"
    },
    changePasswordFormCurrentPassword: {
        en: "Current Password",
        tr: "Şuanki Şifre"
    },
    changePasswordFormNewPassword: {
        en: "New Password",
        tr: "Yeni Şifre"
    },
    changePasswordFormNewPasswordTooShort: {
        en: "Your password needs ${needs_char} more character(s)",
        tr: "Şifren en az ${max_char} karakter olmalı"
    },
    changePasswordFormNewPasswordConfirm: {
        en: "Password Confirmation",
        tr: "Şifre Doğrulama"
    },
    changePasswordFormChangeButton: {
        en: "Change Password",
        tr: "Şifreyi Değiştir"
    },
    changePasswordFormPasswordsNotMatch: {
        en: "Passwords not match",
        tr: "Şifreler uyuşmuyor"
    },
    changePasswordFormSuccessToast: {
        en: "Password successfully changed",
        tr: "Şifre başarıyla değiştirildi"
    },
    pageInfoTotalRecords: {
        en: "(Total {total} records)",
        tr: "(Toplam {total} kayıt)"
    },
    sideMenuPersonalWorkspace: {
        en: "Your Personal Workspace",
        tr: "Kişisel Çalışma Alanın"
    },
    sideMenuWorkspaceMembers: {
        en: "Members",
        tr: "Üyeler"
    },
    sideMenuWorkspaceTeams: {
        en: "Teams",
        tr: "Ekipler"
    },
    sideMenuWorkspaceCurrentTeam: {
        en: "Current Team",
        tr: "Ekip"
    },
    sideMenuWorkspaceMembersMore: {
        en: "...${number} more",
        tr: "...${number} daha"
    },
    sideMenuWorkspaceInviteMember: {
        en: "Add People",
        tr: "Kişi Ekle"
    },
    sideMenuTeamTopicsMore: {
        en: "${number} more",
        tr: "${number} daha"
    },
    sideMenuTeamTopicsNew: {
        en: "New Topic",
        tr: "Yeni Konu"
    },
    sideMenuTeamMembers: {
        en: "Team members",
        tr: "Ekip üyeleri"
    },
    sideMenuTeamHome: {
        en: "Team Home",
        tr: "Ekip Anasayfası"
    },
    sideMenuTeamSettings: {
        en: "Team settings",
        tr: "Ekip ayarları"
    },
    sideMenuActionsTeams: {
        en: "Actions",
        tr: "Aksiyonlar"
    },
    sideMenuNewTask: {
        en: "New Task",
        tr: "Yeni Görev"
    },
    sideMenuInbox: {
        en: "Inbox",
        tr: "Gelen Kutusu"
    },
    sideMenuActivities: {
        en: "Latest Activities",
        tr: "Son Aktiviteler"
    },
    sideMenuMyAssignments: {
        en: "Assignments",
        tr: "Atananlar"
    },
    sideMenuTeamListNoTeam: {
        en: "Create a team to track your tasks",
        tr: "Görevlerini takip etmek için bir ekip oluştur"
    },
    sideMenuTeamNoTopics: {
        en: "Create a topic to label your tasks",
        tr: "Bir konu oluştur ve görevlerini etiketle"
    },
    sideMenuTeamTopics: {
        en: "Topics",
        tr: "Konular"
    },
    sideMenuTeamTasks: {
        en: "Task",
        tr: "Görevler"
    },
    sideMenuTeamTimeBased: {
        en: "By date",
        tr: "Tarihe göre"
    },
    sideMenuTeamStatusBased: {
        en: "By status",
        tr: "Duruma göre"
    },
    sideMenuTeamThisWeek: {
        en: "This Week",
        tr: "Bu Hafta"
    },
    sideMenuTeamThisMonth: {
        en: "This Month",
        tr: "Bu Ay"
    },
    sideMenuTeamBacklog: {
        en: "Backlog",
        tr: "Geri Plan"
    },
    sideMenuTeamActiveTaskList: {
        en: "Active",
        tr: "Aktif"
    },
    sideMenuTeamTaskListAll: {
        en: "All",
        tr: "Tümü"
    },
    sideMenuTeamArchive: {
        en: "Archive",
        tr: "Arşiv"
    },
    sideMenuCalendar: {
        en: "Calendar",
        tr: "Takvim"
    },
    tabBarMenu: {
        en: "Menu",
        tr: "Menü"
    },
    formRequiredField: {
        en: "Required Field",
        tr: "Zorunlu Alan"
    },
    newTaskModalTitle: {
        en: "New Task",
        tr: "Yeni Görev"
    },
    newTaskModalTeamSelectLabel: {
        en: "Team",
        tr: "Ekip"
    },
    newTaskModalTaskTitle: {
        en: "Title",
        tr: "Başlık"
    },
    newTaskModalTaskDescription: {
        en: "Detail",
        tr: "Detay"
    },
    newTaskModalTaskAssignedDate: {
        en: "Assigned date",
        tr: "Planlanan gün"
    },
    newTaskModalTaskDueDate: {
        en: "Due date",
        tr: "Son tarih"
    },
    newTaskModalTaskTopicLabel: {
        en: "Topic",
        tr: "Konu"
    },
    newTaskModalTaskAssignedToLabel: {
        en: "Assigned to",
        tr: "Atanan kişi"
    },
    newTaskModalTaskTopicNoContentValue: {
        en: "None",
        tr: "Seçilmedi"
    },
    newTaskModalTaskTopicNoContentTooltip: {
        en: "We couldn't find any topics for this team",
        tr: "Bu ekip için oluşturulmuş bir konu bulamadık"
    },
    newTaskModalAssignToYourself: {
        en: "Assign to me",
        tr: "Bana Ata"
    },
    newTaskModalCreate: {
        en: "Create Task",
        tr: "Görev Oluştur"
    },
    newTaskModalCancel: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    newTaskFormTitleRequiredField: {
        en: "Task title can not be empty",
        tr: "Görev başlığı boş olamaz"
    },
    newEventFormTitleRequiredField: {
        en: "Event title can not be empty",
        tr: "Etkinlik başlığı boş olamaz"
    },
    teamOptionsMenu: {
        en: "Team Options",
        tr: "Ekip Seçenekleri"
    },
    teamSelectMenu: {
        en: "Teams",
        tr: "Ekipler"
    },
    teamOptionsCurrentTeam: {
        en: "(Current)",
        tr: "(Şuanki)"
    },
    teamOptionsSelectActiveTeamTitle: {
        en: "Change team",
        tr: "Görüntülenen ekibi değiştir"
    },
    newTastCreatedToastText: {
        en: "Task created. \"${taskNo}\"",
        tr: "Görev oluşturuldu. \"${taskNo}\""
    },
    newTastCreatedToastGoToTask: {
        en: "View",
        tr: "Görüntüle"
    },
    newTastCreatedToastCopyUrl: {
        en: "Copy link",
        tr: "Linki Kopyala"
    },
    newTaskCreatedToastCopiedToClipboard: {
        en: "Link copied to clipboard",
        tr: "Link panoya kopyalandı"
    },
    taskDetailPageDescription: {
        en: "Description",
        tr: "Açıklama"
    },
    taskDetailPagePeope: {
        en: "Related People",
        tr: "İlgili Kişiler"
    },
    taskDetailPageCreatedBy: {
        en: "Created By: ",
        tr: "Oluşturan: "
    },
    taskDetailPageAssignedTo: {
        en: "Assignee: ",
        tr: "Atanan: "
    },
    taskDetailPageCreatedAt: {
        en: "Created at",
        tr: "Oluşturma zamanı"
    },
    teamWeeklyScreenBreadcrumbLabel: {
        en: "Weekly Tasks",
        tr: "Haftalık Görevler"
    },
    teamWeeklyScreenWeekNoTitle: {
        en: "Week {weekNo}",
        tr: "{weekNo}. Hafta"
    },
    teamWeeklyScreenWeekStartEndTo: {
        en: "to",
        tr: "-"
    },
    teamWeeklyScreenWeeklyPlanSectionTitle: {
        en: "Weekly Plan",
        tr: "Haftalık Plan"
    },
    teamWeeklyScreenTaskWorkflowStatusSectionTitle: {
        en: "Task Statuses",
        tr: "Görev Durumları"
    },
    taskWeekCardTaskStartedBeforeThisWeekTooltip: {
        en: "Started back at ${date}",
        tr: "${date} tarihinde başladı"
    },
    taskWeekCardTaskDueThisWeekTooltip: {
        en: "Due ${date}",
        tr: "Son tarih ${date}"
    },
    taskWeekCardTaskAssignedToTooltip: {
        en: "Assigned to ${to}",
        tr: "Atanan kişi: ${to}"
    },
    taskWeekCardTaskHasNoAssignedToTooltip: {
        en: "Assign to somebody",
        tr: "Birine ata"
    },
    teamSettingsScreenBreadcrumbLabel: {
        en: "Settings",
        tr: "Ayarlar"
    },
    teamSettingsScreenWorkflowSectionDescription: {
        en: "Workflows define the type and order of statuses that tasks go through from start to completion Here you can customize and re-order the workflow statuses.",
        tr: "İş akışları görevlerin başlangıçtan bitişe dek geçeceği durumları belirtir. Buradan iş akış durumlarını kişiselleştirebilirsiniz."
    },
    workflowGroupTitle_BACKLOG: {
        en: "Backlog",
        tr: "Bekleyen"
    },
    workflowGroupTitle_NOT_STARTED: {
        en: "Not Started",
        tr: "Henüz Başlamamış"
    },
    workflowGroupTitle_STARTED: {
        en: "Started",
        tr: "Başlamış"
    },
    workflowGroupTitle_COMPLETED: {
        en: "Completed",
        tr: "Tamamlanan"
    },
    workflowGroupTitle_CANCELLED: {
        en: "Cancelled",
        tr: "Vazgeçildi"
    },
    workflowStatusOrderDownTooltip: {
        en: "Move Down",
        tr: "Aşağı Taşı"
    },
    workflowStatusOrderUpTooltip: {
        en: "Move Up",
        tr: "Yukarı Taşı"
    },
    workflowStatusEditTooltip: {
        en: "Edit",
        tr: "Düzenle"
    },
    workflowStatusDeleteTooltip: {
        en: "Delete",
        tr: "Sil"
    },
    workflowStatusNameEditSave: {
        en: "Save",
        tr: "Kaydet"
    },
    workflowStatusNameEditCancel: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    workflowStatusDragTooltip: {
        en: "Drag to reorder",
        tr: "Sıralamak için sürükleyin"
    },
    workflowStatusAddButton: {
        en: "Add status",
        tr: "Durum ekle"
    },
    workflowStatusAddPlaceholder: {
        en: "New status name",
        tr: "Yeni durum adı"
    },
    workflowStatusAddSave: {
        en: "Add",
        tr: "Ekle"
    },
    workflowStatusAddCancel: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    workflowStatusDeleteAreYouSureTitle: {
        en: "Delete workflow status",
        tr: "İş akışı durumunu sil"
    },
    workflowStatusDeleteAreYouSureText: {
        en: "This workflow status will be deleted. Tasks that use it keep their history, but the status is no longer selectable.",
        tr: "Bu iş akışı durumu silinecek. Durumu kullanan görevlerin geçmişi korunur, ancak durum artık seçilemez."
    },
    workflowStatusDeleteAreYouSureConfirmLabel: {
        en: "Delete",
        tr: "Sil"
    },
    workflowStatusAddFailed: {
        en: "Workflow status could not be added.",
        tr: "İş akışı durumu eklenemedi."
    },
    workflowStatusDeleteFailed: {
        en: "Workflow status could not be deleted.",
        tr: "İş akışı durumu silinemedi."
    },
    workflowStatusReorderFailed: {
        en: "Workflow status order could not be changed.",
        tr: "İş akışı durum sıralaması değiştirilemedi."
    },
    teamMonthlyScreenBreadcrumbLabel: {
        en: "Monthly Tasks",
        tr: "Aylık Görevler"
    },
    teamMonthlyScreenPeriodStartEndTo: {
        en: "to",
        tr: "-"
    },
    teamMonthlyScreenPeriodPlanSectionTitle: {
        en: "Monthly Plan",
        tr: "Aylık Plan"
    },
    newTopicScreenTitle: {
        en: "New Topic",
        tr: "Yeni Konu"
    },
    newTopicScreenDescription: {
        en: "Give the topic a name, a tag and a color, then use it to label this team's tasks.",
        tr: "Konuya bir ad, etiket ve renk verin, sonra bu takımın görevlerini onunla etiketleyin."
    },
    topicFormName: {
        en: "Name",
        tr: "Ad"
    },
    topicFormTag: {
        en: "Tag",
        tr: "Etiket"
    },
    topicFormTagExplaination: {
        en: "The topic tag serves to identify the subject of the task without entering task details page.",
        tr: "Konu etiketi, görev detay sayfasına girmeden görevin hangi konuda olduğunu belirtmeye yarar."
    },
    topicFormColor: {
        en: "Color",
        tr: "Renk"
    },
    topicFormSave: {
        en: "Save",
        tr: "Kaydet"
    },
    topicFormDelete: {
        en: "Delete",
        tr: "Sil"
    },
    topicFormDeleteAreYouSureTitle: {
        en: "Delete Topic",
        tr: "Konuyu Sil"
    },
    topicFormDeleteAreYouSureText: {
        en: "Are you sure you want to delete this topic?",
        tr: "Bu konuyu silmek istediğinizden emin misiniz?"
    },
    sideMenuTeamThreads: {
        en: "Threads",
        tr: "Tartışmalar"
    },
    sideMenuTeamTaskBoards: {
        en: "Boards",
        tr: "Panolar"
    },
    topicEditScreenTitle: {
        en: "Edit Topic",
        tr: "Konuyu Düzenle"
    },
    topicEditScreenDescription: {
        en: "Change this topic's name, tag or color. Tasks already labeled with it keep the label.",
        tr: "Bu konunun adını, etiketini veya rengini değiştirin. Bu konuyla etiketlenmiş görevler etiketini korur."
    },
    taskDetalPageTaskDescription: {
        en: "No description",
        tr: "Açıklama girilmedi"
    },
    taskDescriptionEdit: {
        en: "Edit",
        tr: "Düzenle"
    },
    taskDescriptionSave: {
        en: "Save",
        tr: "Kaydet"
    },
    taskDescriptionSaving: {
        en: "Saving",
        tr: "Kayıt ediliyor"
    },
    taskDescriptionCancel: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    taskTitleTooShort: {
        en: "Please type more",
        tr: "Daha uzun bir başlık girin"
    },
    taskDetailInfoActionBarAssignTopic: {
        en: "Assign a topic",
        tr: "Bir konu ata"
    },
    taskDetailAssignedDate: {
        en: "Assigned date",
        tr: "Planlanan tarih"
    },
    taskDetailAddAssignedDate: {
        en: "Add Assigned date",
        tr: "Planlanan Tarih Ata"
    },
    taskDetailDueDate: {
        en: "Due date",
        tr: "Son tarih"
    },
    taskDetailAddDueDate: {
        en: "Add Due date",
        tr: "Son Tarih Ata"
    },
    taskDetailCopyLinkTooltip: {
        en: "Copy Link",
        tr: "Linki Kopyala"
    },
    taskDetailCollaborators: {
        en: "Collaborators",
        tr: "Ortak çalışanlar"
    },
    taskDetailAddCollaborators: {
        en: "Add collaborators",
        tr: "Ortak çalışan ekle"
    },
    taskDetailAssignToAccount: {
        en: "Unassigned",
        tr: "Kimseye Atanmadı"
    },
    taskDetailAssignedTo: {
        en: "Assigned to",
        tr: "Atandı"
    },
    taskDetailChangeWorkflowStatusTooltip: {
        en: "Change workflow status",
        tr: "İş akış durumunu değiştir"
    },
    changeTaskWorkflowStatusModalTitle: {
        en: "Change Workflow Status",
        tr: "İş Akış Durumunu Değiştir"
    },
    taskDetailChangeTopicTooltip: {
        en: "Change task topic",
        tr: "İşin konusunu değiştir"
    },
    changeTaskDateTitle: {
        en: "Change Task Dates",
        tr: "Görev Tarihlerini Değiştir"
    },
    changeTaskDateTitle_assigned: {
        en: "Change Assigned Date",
        tr: "Planlanan Günü Değiştir"
    },
    changeTaskDateTitle_due: {
        en: "Change Due Date",
        tr: "Son Tarihi Değiştir"
    },
    changeTaskDateDateLabel_assigned: {
        en: "Please select new assigned date",
        tr: "Yeni bir planlanan gün seçin"
    },
    changeTaskDateDateLabel_due: {
        en: "Please select new due date",
        tr: "Yeni bir son gün seçin"
    },
    changeTaskDateDateLabelRemove: {
        en: "Remove Date",
        tr: "Seçimi Kaldır"
    },
    changeTaskDateThisWeek: {
        en: "This Week",
        tr: "Bu Hafta"
    },
    changeTaskDateNextWeek: {
        en: "Next Week",
        tr: "Sonraki Hafta"
    },
    changeTaskDateToday: {
        en: "Today",
        tr: "Bugün"
    },
    changeTaskDateDayAfter: {
        en: "Day After",
        tr: "Sonraki Gün"
    },
    changeTaskDateTomorrow: {
        en: "Tomorrow",
        tr: "Yarın"
    },
    changeTaskDateDueDateIsBeforeAssignedDate: {
        en: "Due date can not be before assigned date",
        tr: "Son Tarih, Planlanan Günden önce olamaz "
    },
    changeTaskDateDateLabelSave: {
        en: "Save",
        tr: "Kaydet"
    },
    changeTaskAssigneeModalTitle: {
        en: "Change Assignee",
        tr: "Atanan Kişiyi Değiştir"
    },
    changeTaskAssigneeModalFilterLabel: {
        en: "Filter team members by name",
        tr: "Ekip üyelerini isme göre filtrele"
    },
    changeTaskAssigneeModalFilteredListEmpty: {
        en: "No one found",
        tr: "Hiç kimse bulunamadı"
    },
    changeTaskAssigneeModalRemove: {
        en: "Remove Assignee",
        tr: "Atamayı Kaldır"
    },
    taskWorkflowActivityInfoLabel_MEMBER_JOIN: {
        en: "",
        tr: ""
    },
    taskWorkflowActivityInfoLabel_MEMBER_LEFT: {
        en: "",
        tr: ""
    },
    taskWorkflowActivityInfoLabel_MEMBER_REMOVED: {
        en: "",
        tr: ""
    },
    taskWorkflowActivityInfoLabel_MEMBER_REQUESTED_ACCESS: {
        en: "",
        tr: ""
    },
    taskWorkflowActivityInfoLabel_CHECKLIST_INITIALIZED: {
        en: "initialized a checklist.",
        tr: "bir kontrol listesi oluşturdu."
    },
    taskWorkflowActivityInfoLabel_CHECKLIST_REMOVED: {
        en: "removed checklist.",
        tr: "Kontrol listesi silindi."
    },
    taskWorkflowActivityInfoLabel_CHECKLIST_TITLE_CHANGED: {
        en: "changed checklist title.",
        tr: "kontrol listesi başlığını değiştirildi."
    },
    taskWorkflowActivityInfoLabel_CHECKLIST_ITEM_CHECKED_STATUS_CHANGED: {
        en: "changed checklist item status.",
        tr: "kontrol listesi maddesinin durumunu değiştirdi."
    },
    taskWorkflowActivityInfoLabel_CHECKLIST_ITEM_LABEL_CHANGED: {
        en: "changed checklist item label.",
        tr: "kontrol listesi maddesinin i̇çeriğini değiştirdi."
    },
    taskWorkflowActivityInfoLabel_CHECKLIST_ITEM_REMOVED: {
        en: "removed checklist item.",
        tr: "kontrol listesi maddesini sildi."
    },
    taskWorkflowActivityInfoLabel_CHECKLIST_ITEM_INITIALIZED: {
        en: "initialized checklist item.",
        tr: "kontrol listesi maddesi oluşturdu."
    },
    taskWorkflowActivityInfoLabel_TASK_INITIALIZED: {
        en: "has created the task.",
        tr: "görev oluşturdu."
    },
    taskWorkflowActivityInfoLabel_TASK_CLOSED: {
        en: "has closed the task.",
        tr: "görevi sonlandırdı."
    },
    taskWorkflowActivityInfoLabel_EDIT_TASK_TITLE: {
        en: "has changed task title.",
        tr: "başlığı değiştirdi."
    },
    taskWorkflowActivityInfoLabel_EDIT_TASK_DESC: {
        en: "has changed task decription.",
        tr: "açıklamayı değiştirdi."
    },
    taskWorkflowActivityInfoLabel_TASK_UPDATE_TOPIC: {
        en: "has changed task topic.",
        tr: "görev konusunu değiştirdi."
    },
    taskWorkflowActivityInfoLabel_TASK_UPDATE_WORKFLOW_STATUS: {
        en: "has changed workflow status.",
        tr: "görev durumunu değiştirdi."
    },
    taskWorkflowActivityInfoLabel_TASK_CHANGE_ASSIGNEE: {
        en: "has changed assignee.",
        tr: "atanan kişiyi değiştirdi."
    },
    taskWorkflowActivityInfoLabel_TASK_CHANGE_COLLABORATOR_LIST: {
        en: "has changed collaborators.",
        tr: "ortak çalışanları değiştirdi."
    },
    taskWorkflowActivityInfoLabel_TASK_CHANGE_ASSIGNED_DATE: {
        en: "has changed assigned date.",
        tr: "planlanan tarihi değiştirdi."
    },
    taskWorkflowActivityInfoLabel_TASK_CHANGE_DUE_DATE: {
        en: "has changed due date.",
        tr: "son tarihi değiştirdi."
    },
    taskWorkflowActivityInfoLabel_RELATION_INITIALIZED: {
        en: "has initialized new task relation.",
        tr: "görev ilişkisi oluşturdu."
    },
    taskWorkflowActivityInfoLabel_RELATION_REMOVED: {
        en: "has removed task relation.",
        tr: "görev ilişkisini kaldırdı."
    },
    taskWorkflowActivityInfoLabel_ATTACHMENT_ADDED: {
        en: "has added an attachment.",
        tr: "bir dosya ekledi."
    },
    taskWorkflowActivityInfoLabel_ATTACHMENT_DELETED: {
        en: "has deleted an attachment.",
        tr: "bir dosya sildi."
    },
    taskWorkflowActivityInfoLabel_TASK_BOARD_ENTRY_INIT: {
        en: "has added task to a board.",
        tr: "görevi bir panoya ekledi."
    },
    taskWorkflowActivityInfoLabel_TASK_BOARD_ENTRY_REMOVED: {
        en: "has removed task from a board.",
        tr: "görevi bir panodan kaldırdı."
    },
    taskWorkflowActivityInfoLabel_TASK_BOARD_ENTRY_ORDER_CHANGE: {
        en: "has changed task order from a board.",
        tr: "görevin bir panodaki sırasını değiştirdi."
    },
    taskWorkflowActivityInfoLabel_TASK_NEW_COMMENT: {
        en: "added new comment.",
        tr: " yeni bir yorum ekledi."
    },
    taskWorkflowActivityInfoLabel_TASK_PROJECT_ASSIGNMENT_UPDATE: {
        en: "has updated project assignment.",
        tr: "proje atamasını güncelledi."
    },
    taskWorkflowActivityInfoLabel_TASK_MILESTONE_ASSIGNMENT_UPDATE: {
        en: "has updated project milestone assignment.",
        tr: "proje hedef noktası atamasını güncelledi."
    },
    taskWorkflowActivityInfoLabel_TASK_UPDATE_CUSTOM_FIELD: {
        en: "has changed a custom field.",
        tr: "bir özel alanı değiştirdi."
    },
    taskActivityCustomFieldChangedLabel: {
        en: "has changed the \"${fieldName}\" field.",
        tr: "\"${fieldName}\" alanını değiştirdi."
    },
    dateDiffLabelDateInDays: {
        en: "${num} days ago.",
        tr: "${num} gün önce"
    },
    dateDiffLabelDateInHours: {
        en: "${num} hours ago.",
        tr: "${num} saat önce"
    },
    dateDiffLabelDateInMinutes: {
        en: "${num} minutes ago.",
        tr: "${num} dakika önce"
    },
    dateDiffLabelDateJustNow: {
        en: "Just now",
        tr: "Biraz önce"
    },
    taskWorkflowActivityInfoDescriptionShowMore: {
        en: "Show Diff",
        tr: "Farkı Göster"
    },
    taskWorkflowActivityInfoDescriptionShowLess: {
        en: "Show Less",
        tr: "Gizle"
    },
    taskWorkflowActivityInfoAssigneeNoone: {
        en: "No one",
        tr: "Hiç Kimse"
    },
    taskWorkflowActivityInfoAssigneeNoDate: {
        en: "No Date",
        tr: "Tarih Seçilmedi"
    },
    taskListScreenBreadcrumb_active: {
        en: "Active",
        tr: "Aktif"
    },
    taskListScreenBreadcrumb_backlog: {
        en: "Backlog",
        tr: "Geri Plan"
    },
    taskListScreenBreadcrumb_archive: {
        en: "Archive",
        tr: "Arşiv"
    },
    taskListScreenBreadcrumb_all: {
        en: "All Tasks",
        tr: "Tüm Görevler"
    },
    workflowTaskListEmpty: {
        en: "Task list is empty",
        tr: "Görev listesi boş"
    },
    newWorkspaceButtonTooltip: {
        en: "Create a new workspace",
        tr: "Yeni çalışma alanı oluştur"
    },
    newWorkspaceModalTitle: {
        en: "New Workspace",
        tr: "Yeni Çalışma Alanı"
    },
    newWorkspaceFormWorkspaceTitle: {
        en: "Workspace name",
        tr: "Çalışma alanı adı"
    },
    newWorkspaceFormWorkspaceHandleShort: {
        en: "Workspace URL",
        tr: "Çalışma Alanı Linki"
    },
    newWorkspaceFormWorkspaceHandleInfo: {
        en: "${host}/${username}",
        tr: "${host}/${username}"
    },
    newWorkspaceFormWorkspaceDescription: {
        en: "Description (Optional)",
        tr: "Açıklama (Zorunlu Değil)"
    },
    newWorkspaceFormCreate: {
        en: "Create",
        tr: "Oluştur"
    },
    newWorkspaceFormCancel: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    newWorkspaceFormPersonalTitle: {
        en: "Personal Workspace",
        tr: "Kişisel Çalışma Alanı"
    },
    newWorkspaceFormCollaborativeTitle: {
        en: "Collaborative Workspace",
        tr: "Kolektif Çalışma Alanı"
    },
    newWorkspaceFormSearchTitle: {
        en: "Search Existing",
        tr: "Var olanları ara"
    },
    newWorkspaceFormPersonalText: {
        en: "You can track your tasks create reminders etc.",
        tr: "Görevlerinizi takip edebilir anımsatıcılar oluşturabilirsiniz."
    },
    newWorkspaceFormCollaborativeText: {
        en: "You can invite other people to this workspace. You can create teams and assign tasks to people.",
        tr: "Diğer kişileri bu çalışma alanına davet edebilir, ekipler oluşturabilir ve kişilere görevler atayabilirsiniz."
    },
    newWorkspaceFormSearchText: {
        en: "Search and join existing workspace.",
        tr: "Katılmak için var olan bir çalışma alanı arayın."
    },
    newWorkspaceTitlePostFix: {
        en: "${username}'s Workspace",
        tr: "${username}'ın Çalışma Alanı"
    },
    newTeamModalTitle: {
        en: "New Team",
        tr: "Yeni Ekip"
    },
    newTeamFormName: {
        en: "Team name",
        tr: "Ekip adı"
    },
    newTeamFormTag: {
        en: "Tag (short code for easy access. For example Sales -> SLS)",
        tr: "Ekip kısa kodu (Kolay erişim için. Örneğin Satış -> STS)"
    },
    newTeamTaskVisibility: {
        en: "Task visibility",
        tr: "Görev görünülülürlüğü"
    },
    currentWorkspaceHeaderWorkspaceDetail: {
        en: "Workspace detail",
        tr: "Çalışma Alanı detayları"
    },
    taskDetailCreateRelatedTasklist: {
        en: "Link Task",
        tr: "Görev İlişkilendir"
    },
    taskSubtaskList: {
        en: "Sub Tasks",
        tr: "Alt Görevler"
    },
    taskSubtaskListEmpty: {
        en: "No sub tasks found for current task",
        tr: "Bu görev için iliştirilmiş herhangi bir alt görev bulunamadı"
    },
    taskSubtaskListAddNewTaskButton: {
        en: "New Task",
        tr: "Yeni Görev"
    },
    taskSubtaskListAddExistingTaskButton: {
        en: "Existing Task",
        tr: "Var Olan Görev"
    },
    taskSubtaskListAddNewTaskButtonTooltip: {
        en: "Create a new subtask",
        tr: "Alt görev oluştur"
    },
    taskSubtaskListAddExistingTaskButtonTooltip: {
        en: "Add existing task as a new subtask",
        tr: "Var olan görevi ilişkilendir"
    },
    searchTaskModalTitle: {
        en: "Search Task",
        tr: "Görev Ara"
    },
    searchTaskModalPlaceholder: {
        en: "Search task by title",
        tr: "Görev başlığına göre ara"
    },
    searchTaskModalInitialState: {
        en: "To list tasks search with title",
        tr: "Görevleri listelemek için bir görev başlığı ara"
    },
    searchTaskModalEmptyState: {
        en: "No task found",
        tr: "Görev bulunamadı"
    },
    globalSearchModalPlaceholder: {
        en: "Search tasks, notes and files",
        tr: "Görev, not ve dosyalarda ara"
    },
    globalSearchModalTabAll: {
        en: "All",
        tr: "Tümü"
    },
    globalSearchModalTabTasks: {
        en: "Tasks",
        tr: "Görevler"
    },
    globalSearchModalTabNotes: {
        en: "Notes",
        tr: "Notlar"
    },
    globalSearchModalTabFiles: {
        en: "Files",
        tr: "Dosyalar"
    },
    globalSearchModalSeeAll: {
        en: "See all",
        tr: "Tümünü gör"
    },
    globalSearchModalCancel: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    globalSearchModalClear: {
        en: "Clear",
        tr: "Temizle"
    },
    globalSearchModalTopic: {
        en: "Topic",
        tr: "Konu"
    },
    globalSearchModalFolder: {
        en: "Folder",
        tr: "Klasör"
    },
    globalSearchModalRootFolder: {
        en: "Root folder",
        tr: "Ana Dizin"
    },
    globalSearchModalOpenContainingFolder: {
        en: "Open containing folder",
        tr: "Bulunduğu klasörü aç"
    },
    globalSearchModalInitialState: {
        en: "Type to search tasks, notes and files",
        tr: "Görev, not ve dosyaları aramak için yazın"
    },
    globalSearchModalEmptyState: {
        en: "No results",
        tr: "Sonuç bulunamadı"
    },
    globalSearchModalLoadMore: {
        en: "Load more",
        tr: "Daha fazla göster"
    },
    taskRelationUnlink_dialogModalTitle: {
        en: "Remove Relation",
        tr: "İlişiği Kes"
    },
    taskRelationUnlink_dialogModalContent: {
        en: "Are you sure to remove this task relation?",
        tr: "Bu görev ile ilişiği kesmekten emin misiniz?"
    },
    taskRelationUnlink_dialogModalConfirmLabel: {
        en: "Remove",
        tr: "İlişiği Kes"
    },
    dialogModalGenericCloseLabel: {
        en: "Dismiss",
        tr: "Vazgeç"
    },
    taskActivityListTitle: {
        en: "Activities",
        tr: "Aktivite"
    },
    taskRelationListTitle: {
        en: "Relations",
        tr: "İlişkili"
    },
    textEditorBold: {
        en: "Bold",
        tr: "Bold"
    },
    textEditorItalic: {
        en: "Italic",
        tr: "Italic"
    },
    textEditorHeading: {
        en: "Heading",
        tr: "Başlık"
    },
    textEditorQuote: {
        en: "Quote",
        tr: "Alıntı"
    },
    textEditorUl: {
        en: "List",
        tr: "Liste"
    },
    textEditorOl: {
        en: "Ordered List",
        tr: "Sıralı Liste"
    },
    textEditorTaskList: {
        en: "Checklist",
        tr: "Kontrol Listesi"
    },
    textEditorInsertTable: {
        en: "Insert Table",
        tr: "Tablo Ekle"
    },
    textEditorAddColumnBefore: {
        en: "Add Column Before",
        tr: "Sola Sütun Ekle"
    },
    textEditorAddColumnAfter: {
        en: "Add Column After",
        tr: "Sağa Sütun Ekle"
    },
    textEditorDeleteColumn: {
        en: "Delete Column",
        tr: "Sütunu Sil"
    },
    textEditorAddRowBefore: {
        en: "Add Row Above",
        tr: "Üste Satır Ekle"
    },
    textEditorAddRowAfter: {
        en: "Add Row Below",
        tr: "Alta Satır Ekle"
    },
    textEditorDeleteRow: {
        en: "Delete Row",
        tr: "Satırı Sil"
    },
    textEditorMergeCells: {
        en: "Merge Cells",
        tr: "Hücreleri Birleştir"
    },
    textEditorSplitCell: {
        en: "Split Cell",
        tr: "Hücreyi Böl"
    },
    textEditorToggleHeaderRow: {
        en: "Toggle Header Row",
        tr: "Başlık Satırı"
    },
    textEditorToggleHeaderColumn: {
        en: "Toggle Header Column",
        tr: "Başlık Sütunu"
    },
    textEditorDeleteTable: {
        en: "Delete Table",
        tr: "Tabloyu Sil"
    },
    taskRowMoreActionsLabel: {
        en: "More actions",
        tr: "Diğer işlemler"
    },
    taskDetailRemindersButtonLabel: {
        en: "Reminders",
        tr: "Anımsatıcılar"
    },
    taskReminderListModalTitle: {
        en: "Reminders",
        tr: "Anımsatıcılar"
    },
    taskReminderListModalNoRemindersExist: {
        en: "There isn't any reminders related to this task.",
        tr: "Bu görev ile ilişkili herhangi bir anımsatıcı bulunamadı."
    },
    taskReminderListModalNewReminder: {
        en: "New Reminder",
        tr: "Yeni Anımsatıcı"
    },
    taskNewReminderModalTitle: {
        en: "New Reminder",
        tr: "Yeni Anımsatıcı"
    },
    taskNewReminderModalSpecificDateLabel: {
        en: "Specific date and time",
        tr: "Belirli bir tarih ve saatte"
    },
    taskNewReminderModalRepeat: {
        en: "Repeat",
        tr: "Yenile"
    },
    taskNewReminderModalRepeatEndDateLabel: {
        en: "End date",
        tr: "Sonlandırma tarihi"
    },
    taskNewReminderModalOnAssignedDateLabel: {
        en: "On assigned date and time",
        tr: "Planlanan gün ve zamanda"
    },
    taskNewReminderModalOnDueDateLabel: {
        en: "On due date and time",
        tr: "Son tarihte"
    },
    taskNewReminderModalReminderRepeatType_NONE: {
        en: "None",
        tr: "Hiçbir Zaman"
    },
    taskNewReminderModalReminderRepeatType_HOURLY: {
        en: "Hourly",
        tr: "Saatlik"
    },
    taskNewReminderModalReminderRepeatType_DAILY: {
        en: "Daily",
        tr: "Günlük"
    },
    taskNewReminderModalReminderRepeatType_WEEKLY: {
        en: "Weekly",
        tr: "Haftalık"
    },
    taskNewReminderModalReminderRepeatType_BIWEEKLY: {
        en: "Biweekly",
        tr: "2 Haftada Bir"
    },
    taskNewReminderModalReminderRepeatType_MONTHLY: {
        en: "Monthly",
        tr: "Aylık"
    },
    taskNewReminderModalReminderRepeatType_EVERY_3_MONTHS: {
        en: "Every 3 Months",
        tr: "Her 3 Ayda Bir"
    },
    taskNewReminderModalReminderRepeatType_EVERY_6_MONTHS: {
        en: "Every 6 Months",
        tr: "Her 6 Ayda Bir"
    },
    taskNewReminderModalReminderRepeatType_YEARLY: {
        en: "Yearly",
        tr: "Yılda Bir"
    },
    taskNewReminderCreateButton: {
        en: "Create Reminder",
        tr: "Anımsatıcı Oluştur"
    },
    taskNewReminderCloseButton: {
        en: "Dismiss",
        tr: "Vazgeç"
    },
    taskNewReminderAddButton: {
        en: "Add Reminder",
        tr: "Anımsatıcı Ekle"
    },
    taskNewReminderProvideFutureDate: {
        en: "Please pick a future date",
        tr: "Lütfen ileri bir tarih seçin"
    },
    taskNewReminderProvideSpecificDate: {
        en: "Please provide a date",
        tr: "Lütfen tarih girin"
    },
    taskNewReminderRepeatEndAfterRemindDate: {
        en: "The end date must be after the reminder date",
        tr: "Bitiş tarihi anımsatma tarihinden sonra olmalı"
    },
    taskNewReminderHintNoAssignedDate: {
        en: "No assigned date",
        tr: "Planlanan tarih yok"
    },
    taskNewReminderHintNoDueDate: {
        en: "No due date",
        tr: "Son tarih yok"
    },
    taskNewReminderHintDatePassed: {
        en: "Date has passed",
        tr: "Tarih geçti"
    },
    taskNewReminderHintAlreadyExists: {
        en: "Already has a reminder",
        tr: "Anımsatıcı zaten var"
    },
    taskNewReminderPresetInOneHour: {
        en: "In 1 hour",
        tr: "1 saat sonra"
    },
    taskNewReminderPresetThisEvening: {
        en: "Today 18:00",
        tr: "Bugün 18:00"
    },
    taskNewReminderPresetTomorrowMorning: {
        en: "Tomorrow 09:00",
        tr: "Yarın 09:00"
    },
    taskNewReminderPresetNextMonday: {
        en: "Next Monday 09:00",
        tr: "Gelecek Pazartesi 09:00"
    },
    taskNewReminderRepeatEndsLabel: {
        en: "Ends",
        tr: "Bitiş"
    },
    taskNewReminderRepeatEndsNever: {
        en: "Never",
        tr: "Hiçbir zaman"
    },
    taskNewReminderRepeatEndsOnDate: {
        en: "On date",
        tr: "Tarihte"
    },
    taskNewReminderSummaryNone: {
        en: "No reminder selected",
        tr: "Anımsatıcı seçilmedi"
    },
    taskNewReminderSummaryFirst: {
        en: "First on ${date}",
        tr: "İlki ${date}"
    },
    taskNewReminderSummaryRepeatUntil: {
        en: "${repeat} until ${date}",
        tr: "${repeat}, ${date} tarihine dek"
    },
    taskReminderCountOne: {
        en: "1 reminder",
        tr: "1 anımsatıcı"
    },
    taskReminderCountMany: {
        en: "${count} reminders",
        tr: "${count} anımsatıcı"
    },
    taskReminderType_ASSIGNED_DATE: {
        en: "Assigned Date",
        tr: "Planlanan Tarih"
    },
    taskReminderType_DUE_DATE: {
        en: "Due Date",
        tr: "Son Tarih"
    },
    taskReminderType_SPECIFIC_DATE: {
        en: "Specific Date",
        tr: "Belirli Tarih"
    },
    reminderListItemRepatInfoLabel: {
        en: "Repats ",
        tr: "Yineleme "
    },
    calendarDayMore: {
        en: "more...",
        tr: "daha..."
    },
    newTaskModalUnsetDate: {
        en: "Unset",
        tr: "Kaldır"
    },
    newTaskModalToday: {
        en: "Today",
        tr: "Bugün"
    },
    newTaskModalTomorrow: {
        en: "Tomorrow",
        tr: "Yarın"
    },
    newTaskModalStartOfNextWeek: {
        en: "Next Week",
        tr: "Sonraki Hafta"
    },
    newTaskModalDayAfterAssignedDate: {
        en: "Day after assigned day",
        tr: "Atanan günün ertesi gün"
    },
    workspaceMenuPersonalTitle: {
        en: "My Personal Workspace",
        tr: "Kişisel Çalışma Alanım"
    },
    allTasksPageListTitle: {
        en: "All Tasks",
        tr: "Tüm Görevler"
    },
    datePickerModalQuickActionToday: {
        en: "Today",
        tr: "Bugün"
    },
    datePickerModalTitle: {
        en: "Pick A Date",
        tr: "Bir Tarih Seç"
    },
    datePickerSelectDate: {
        en: "Select Date",
        tr: "Tarih Seçin"
    },
    topicTaskListName: {
        en: "Listing tasks '${topicTag}'",
        tr: "Görevler listeleniyor '${topicTag}'"
    },
    engageWorkspaceInvitationTitle: {
        en: "${fromName} invited you to join ${workspaceName}",
        tr: "${fromName} seni ${workspaceName} çalışma alanına davet etti"
    },
    engageWorkspaceInvitationAcceptButton: {
        en: "Join",
        tr: "Katıl"
    },
    engageWorkspaceInvitationDeclineButton: {
        en: "Decline",
        tr: "Reddet"
    },
    engageWorkspaceInvitationGoBackButton: {
        en: "Home",
        tr: "Anasayfa"
    },
    engageWorkspaceInvitationYoureLoggedInAs: {
        en: "You're logged in as",
        tr: "Şu kullanıcı olarak oturum açtınız"
    },
    engageWorkspaceInvitationLogout: {
        en: "Logout",
        tr: "Çıkış"
    },
    engageWorkspaceInvitationAboutJinear: {
        en: "Jinear helps you track your tasks collaboratively",
        tr: "Jinear, görevlerinizi çalışma arkadaşlarınızla birlikte takip etmenize yardımcı olur."
    },
    engageWorkspaceInvitationLogOutCurrentAccount: {
        en: "You're logged in as <b>${currentAccountEmail}</b>. This invitation is for <b>${invitationToEmail}</b>. Please logout from your current account to accept invitation.",
        tr: "<b>${currentAccountEmail}</b> hesabı ile oturum açtınız. Bu davetiye <b>${invitationToEmail}</b> kişisine gönderildi. Lütfen devam etmek için oturumu kapatın."
    },
    engageWorkspaceInvitationAccepted: {
        en: "You're now part of the <b>${workspaceName}</b> workspace",
        tr: "Artık <b>${workspaceName}</b> çalışma alanının bir parçasısınız"
    },
    engageWorkspaceInvitationAcceptedLoginInfoText: {
        en: "If you did not have an account before we've created one for you. If you wish, you can log in with the single-use login code we will provide you via email. Or you can generate a new password for your account via forgot password flow.",
        tr: "Daha önce bir hesabınız yoksa, sizin için bir tane oluşturduk. İsterseniz, e-posta yoluyla size sağlayacağımız tek kullanımlık giriş kodu ile giriş yapabilirsiniz. Veya şifre sıfırlama akışı aracılığıyla hesabınız için yeni bir şifre oluşturabilirsiniz."
    },
    engageWorkspaceInvitationAcceptedLoginWithEmailCode: {
        en: "Login With Email Code",
        tr: "Giriş Kodu ile Oturum Aç"
    },
    engageWorkspaceInvitationAcceptedLoginWithPassword: {
        en: "Login With Password",
        tr: "Şifre ile Oturum Aç"
    },
    engageWorkspaceInvitationAcceptedResetPassword: {
        en: "Reset Password",
        tr: "Şifre Sıfırla"
    },
    sideMenuFooterLogout: {
        en: "Logout",
        tr: "Çıkış Yap"
    },
    sideMenuFooterChangePassword: {
        en: "Change Password",
        tr: "Şifreni Değiştir"
    },
    sideMenuFooterSetPassword: {
        en: "Set Password",
        tr: "Şifreni Belirle"
    },
    workspaceMemberInviteModalTitle: {
        en: "Invite Someone to Workspace",
        tr: "Çalışma Alanına Birini Davet Et"
    },
    workspaceMemberInvititationFormEmailLabel: {
        en: "Email",
        tr: "Email"
    },
    workspaceMemberInvititationFormEmailText: {
        en: "We will send an invitation mail.",
        tr: "Davet edeceğiniz kişiye bir davetiye linki gönderilecek"
    },
    workspaceMemberInvititationFormForRoleLabel: {
        en: "Workspace Role",
        tr: "Çalışma Alanı Yetkisi"
    },
    workspaceMemberInvititationFormForRole_GUEST: {
        en: "Guest",
        tr: "Misafir"
    },
    workspaceMemberInvititationFormForRole_ADMIN: {
        en: "Admin",
        tr: "Yönetici"
    },
    workspaceMemberInvititationFormForRole_MEMBER: {
        en: "Team Member",
        tr: "Ekip Üyesi"
    },
    workspaceMemberInvititationFormForRoleText_GUEST: {
        en: "Guest role is read only. Members only view tasks can not edit them.",
        tr: "Misafir rolünde kullanıcılar görevleri yanlızca görüntüler, değişiklik yapamazlar."
    },
    workspaceMemberInvititationFormForRoleText_ADMIN: {
        en: "Admins can add new members to workspace, initialize and edit teams, tasks etc.",
        tr: "Yöneticiler çalışma alanına yeni kişiler davet edebilir. Ekipleri ve taskları oluşturabilir ve düzenleyebilirler. "
    },
    workspaceMemberInvititationFormForRoleText_MEMBER: {
        en: "Members can create and edit tasks but can not change workspace settings and members.",
        tr: "Ekip üyeleri görevler oluşturabilir ve düzenleyebilirler ancak çalışma alanı ayarlarını değiştiremez, üye ekleyip çıkartamazlar."
    },
    workspaceMemberInvititationFormInitialTeam: {
        en: "Initial Team",
        tr: "Dahil Olacağı Ekip"
    },
    workspaceMemberInvititationFormInitialTeamText: {
        en: "Member can be added/removed to other teams later.",
        tr: "Üye daha sonra diğer ekiplere de eklenip çıkarılabilir."
    },
    workspaceMemberInvititationFormSubmit: {
        en: "Invite",
        tr: "Davet Et"
    },
    activeInvitationListTitle: {
        en: "Active Invitations",
        tr: "Bekleyen Davetler"
    },
    activeInvitationListEmptyMessage: {
        en: "No active invitations found",
        tr: "Bekleyen davetiye bulunamadı"
    },
    activeInvitationCancel: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    activeWorkspaceMemberListEmptyMessage: {
        en: "No members found",
        tr: "Hiçbir üye bulunamadı"
    },
    activeWorkspaceMemberListTitle: {
        en: "Workspace Members",
        tr: "Çalışma Alanı Üyeleri"
    },
    activeWorkspaceMemberListText: {
        en: "Only accounts below can see workspace content.",
        tr: "Yanlızca aşağıdaki hesaplar çalışma alanı içeriğine erişebilir."
    },
    activeWorkspaceMemberKick: {
        en: "Kick Member",
        tr: "Üyeyi At"
    },
    makeChannelMemberAdmin: {
        en: "Make Admin",
        tr: "Yönetici Yap"
    },
    makeChannelMemberMember: {
        en: "Remove Admin",
        tr: "Yöneticiliği Kaldır"
    },
    workspaceMemberRole_OWNER: {
        en: "Owner",
        tr: "Alan Sahibi"
    },
    workspaceMemberRole_ADMIN: {
        en: "Admin",
        tr: "Yönetici"
    },
    workspaceMemberRole_MEMBER: {
        en: "Member",
        tr: "Ekip Üyesi"
    },
    workspaceMemberRole_GUEST: {
        en: "Guest",
        tr: "Misafir"
    },
    deleteWorkspaceInvitationAreYouSureTitle: {
        en: "Remove Invitation",
        tr: "Daveti Geri Çek"
    },
    deleteWorkspaceInvitationAreYouSureText: {
        en: "Are you sure to remove this workspace invitation?",
        tr: "Daveti geri çekmek istediğinize emin misiniz?"
    },
    deleteWorkspaceInvitationAreYouSureConfirmLabel: {
        en: "Remove",
        tr: "Geri çek"
    },
    workspaceMemberScreenBreadcrumbTitle: {
        en: "Workspace Members",
        tr: "Çalışma Alanı Üyeleri"
    },
    workspaceMemberScreenInviteMember: {
        en: "Add People",
        tr: "Kişi Ekle"
    },
    deleteWorkspaceMemberAreYouSureTitle: {
        en: "Kick Member",
        tr: "Üyeyi Çalışma Alanından At"
    },
    deleteWorkspaceMemberAreYouSureText: {
        en: "Are you sure to kick member from this workspace?",
        tr: "Üyeyi çalışma alanından atmak istediğinize emin misiniz?"
    },
    deleteWorkspaceMemberAreYouSureConfirmLabel: {
        en: "Kick",
        tr: "At"
    },
    logoutAreYouSureTitle: {
        en: "Logout",
        tr: "Çıkış Yap"
    },
    logoutAreYouSureText: {
        en: "Are you sure to logout?",
        tr: "Çıkış yapmak istediğinize emin misiniz?"
    },
    logoutPendingDraftsWarning: {
        en: "You have ${count} unsent note(s) stored only on this device. They will be permanently deleted.",
        tr: "Bu cihazda yalnızca yerel olarak duran ${count} gönderilmemiş notunuz var. Bunlar kalıcı olarak silinecek."
    },
    logoutAreYouSureConfirmLabel: {
        en: "Logout",
        tr: "Çık"
    },
    teamMemberScreenBreadcrumbTitle: {
        en: "Team Members",
        tr: "Ekip Üyeleri"
    },
    teamMemberScreenAddMember: {
        en: "Add People",
        tr: "Kişi Ekle"
    },
    teamMemberScreenListTitle: {
        en: "Team Members",
        tr: "Ekip Üyeleri"
    },
    teamMemberScreenListText: {
        en: "Only members below and workspace admins can see team content.",
        tr: "Yanlızca aşağıdaki ekip üyeleri ve çalışma alanı yöneticileri ekip içeriğine erişebilir."
    },
    teamMemberRole_ADMIN: {
        en: "Admin",
        tr: "Yönetici"
    },
    teamMemberRole_MEMBER: {
        en: "Member",
        tr: "Ekip Üyesi"
    },
    teamMemberRole_GUEST: {
        en: "Guest",
        tr: "Misafir"
    },
    deleteTeamMemberAreYouSureTitle: {
        en: "Kick Member",
        tr: "Üyeyi Ekipten At"
    },
    deleteTeamMemberAreYouSureText: {
        en: "Are you sure to kick member from this team?",
        tr: "Üyeyi ekipten atmak istediğinize emin misiniz?"
    },
    deleteTeamMemberAreYouSureConfirmLabel: {
        en: "Kick",
        tr: "At"
    },
    addMemberToTeamModalTitle: {
        en: "Add Someone To Team",
        tr: "Ekibe Birini Ekle"
    },
    addMemberToTeamFormAccountSelectLabel: {
        en: "Select someone from workspace",
        tr: "Eklenecek kişi"
    },
    addMemberToTeamFormAccountSelectNoWorkspaceMembers: {
        en: "There is no suitable person to be added in the workspace.",
        tr: "Çalışma alanında eklenebilecek uygun kimse bulunmuyor."
    },
    addMemberToTeamFormAccountSelectInfo: {
        en: "You can select existing workspace members, if you want to add someone to this workspace please visit ",
        tr: "Var olan çalışma alanı üyelerini seçebilirsiniz. Eğer çalışma alanına birini eklemek istiyorsanız lütfen şuradan devam edin "
    },
    addMemberToTeamFormAccountSelectInfoWorkspaceMembers: {
        en: "Workspace Members",
        tr: "Çalışma Alanı Üyeleri"
    },
    addMemberToTeamFormAccountTeamRole: {
        en: "Team Role",
        tr: "Ekipteki Rolü"
    },
    addMemberToTeamFormRole_ADMIN: {
        en: "Team Admin",
        tr: "Ekip Yöneticisi"
    },
    addMemberToTeamFormRole_MEMBER: {
        en: "Team Member",
        tr: "Ekip Üyesi"
    },
    addMemberToTeamFormRole_GUEST: {
        en: "Guest",
        tr: "Ziyaretçi"
    },
    addMemberToTeamFormRoleText_ADMIN: {
        en: "Team admins can add/remove members to team. Can edit team workflows and tasks.",
        tr: "Ekip yöneticileri ekibe kişi ekleyip çıkartabilir. İş akışlarını ve görevleri düzenleyebilir."
    },
    addMemberToTeamFormRoleText_MEMBER: {
        en: "Team members can edit tasks.",
        tr: "Ekip üyeleri görevler üzerinde değişiklik yapabilirler."
    },
    addMemberToTeamFormRoleText_GUEST: {
        en: "Guests can view tasks. They can not edit tasks.",
        tr: "Ziyaretçiler görevleri yanlızca görüntüleyebilirler. "
    },
    addMemberToTeamFormSubmit: {
        en: "Add",
        tr: "Ekle"
    },
    newWorkspaceScreenTitle: {
        en: "Let's create a initial workspace for you",
        tr: "İlk çalışma alanını yaratalım"
    },
    newWorkspaceScreenText: {
        en: "Workspaces can be personal or shared environments. If you're trying to keep your tasks to yourself continue with a personal workspace or if you work with a team and track tasks together continue with collabrative workspace.",
        tr: "Çalışma alanları kişisel veya paylaşılan ortamlar olabilir. Görevlerinizi kendinize saklamaya çalışıyorsanız kişisel bir çalışma alanıyla devam edin veya ekip olarak çalışıyor ve görevleri birlikte takip ediyorsanız, ortak çalışma alanıyla devam edin."
    },
    newWorkspaceScreenSubtext: {
        en: "You can create more workspaces later.",
        tr: "Daha sonra başka çalışma alanları oluşturabilirsiniz."
    },
    communicationPrefrencesTitle: {
        en: "Communication Prefrences",
        tr: "İletişim Tercihleri"
    },
    communicationPrefrencesEmail: {
        en: "Email",
        tr: "Email"
    },
    communicationPrefrencesPushNotifications: {
        en: "Push Notification",
        tr: "Anlık Bildirimler"
    },
    communicationPrefrencesEmailText: {
        en: "Recieve emails like task reminders. (You will continue receiving system mails like login codes, password reset mails etc.)",
        tr: "Görev anımsatıcıları gibi emailler al. (Şifremi unuttum maili veya giriş kodu gibi sistem mailleri almaya devam edeceksin.)"
    },
    communicationPrefrencesPushNotificationsText: {
        en: "Receive push notifications from your devices related to tasks and etc.",
        tr: "Görevlerinizle ilgili cihazlarınızdan anlık bildirimler alın."
    },
    communicationPrefrencesBrowserNotifications: {
        en: "Browser Notifications",
        tr: "Tarayıcı Bildirimleri"
    },
    communicationPrefrencesBrowserNotificationsEnabled: {
        en: "Notifications are enabled on this device.",
        tr: "Bu cihazda bildirimler etkin."
    },
    communicationPrefrencesBrowserNotificationsBlocked: {
        en: "Notifications are blocked for Jinear in this browser. Allow them from your browser's site settings to receive them again.",
        tr: "Bu tarayıcıda Jinear bildirimleri engellenmiş. Tekrar bildirim almak için tarayıcının site ayarlarından izin ver."
    },
    communicationPrefrencesBrowserNotificationsDisabled: {
        en: "Allow notifications in this browser to receive updates from tasks you subscribe.",
        tr: "Takip ettiğin görevlerden güncelleme almak için bu tarayıcıda bildirimlere izin ver."
    },
    communicationPrefrencesBrowserNotificationsEnableButton: {
        en: "Enable",
        tr: "Etkinleştir"
    },
    communicationPrefrencesBrowserNotificationsUnsupported: {
        en: "This browser does not support notifications.",
        tr: "Bu tarayıcı bildirimleri desteklemiyor."
    },
    notificationPermissionModalTitle: {
        en: "Enable Notifications",
        tr: "Anlık Bildirimleri Etkinleştir"
    },
    notificationPermissionModalAllowPermissions: {
        en: "Enable",
        tr: "Etkinleştir"
    },
    notificationPermissionModalLater: {
        en: "Ask Later",
        tr: "Daha Sonra"
    },
    notificationPermissionModalDismissAndDoNotAskAgain: {
        en: "Reject",
        tr: "Reddet"
    },
    notificationPermissionModalInfoText: {
        en: "To receive updates from tasks you subscribe enable notifications.",
        tr: "Takip ettiğin görevler hakkında bildirim almak için bildirimleri etkinleştir."
    },
    inboxScreenBreadcrumbLabel: {
        en: "Inbox",
        tr: "Gelen Kutusu"
    },
    inboxScreenHeader: {
        en: "Inbox",
        tr: "Gelen Kutusu"
    },
    notificationEventListName: {
        en: "Your notifications",
        tr: "Bildirimlerin"
    },
    notificationEventListEmpty: {
        en: "You don't have any notifications",
        tr: "Hiçbir bildiriminiz bulunmuyor"
    },
    taskStatusChangeModalRemovesRemindersTooltip: {
        en: "Changing to this status will remove existing reminders",
        tr: "Görev bu statuye çekildiğinde tüm hatırlatıcılar kapatılır"
    },
    taskOverviewModalGoToTask: {
        en: "Open in page",
        tr: "Tam sayfa görüntüle"
    },
    newTaskFormSubtaskOfLabel: {
        en: "This task will be subtask of <b>${subtaskOfLabel}</b>",
        tr: "Bu görev, şu göreve alt görev olarak açılıyor. <b>${subtaskOfLabel}</b>"
    },
    checklistNewItemPlaceholder: {
        en: "Type to add new item",
        tr: "Madde eklemek için başlık yazın"
    },
    checklistNewChecklistTitle: {
        en: "Checklist",
        tr: "Kontrol Listesi"
    },
    checklistDeleteButtonTooltip: {
        en: "Delete checklist",
        tr: "Kontrol Listesini Sil"
    },
    checklistItemSaveButton: {
        en: "Save",
        tr: "Kaydet"
    },
    checklistItemDeleteButtonTooltip: {
        en: "Delete item",
        tr: "Maddeyi Sil"
    },
    checklistDeleteAreYouSureTitle: {
        en: "Delete checklist",
        tr: "Kontrol Listesini Sil"
    },
    checklistDeleteAreYouSureText: {
        en: "Are you sure to delete checklist? This action can not be undone!",
        tr: "Kontrol Listesini silmek istediğinizden emin misiniz? Bu işlem geri alınamaz."
    },
    checklistDeleteAreYouSureConfirmText: {
        en: "Delete",
        tr: "Sil"
    },
    taskDetailAddChecklistButtonLabel: {
        en: "Add Checklist",
        tr: "Kontrol Listesi Ekle"
    },
    newChecklistDefaultTitle: {
        en: "Checklist - ${no}",
        tr: "Kontrol Listesi - ${no}"
    },
    taskSubscriptionActionButtonSubscribe: {
        en: "Subscribe",
        tr: "Takip Et"
    },
    taskSubscriptionActionButtonUnsubscribe: {
        en: "Subscribed",
        tr: "Takip Ediliyor"
    },
    taskSubscriptionActionButtonSubscribeTooltip: {
        en: "Stay informed about the process regarding the task",
        tr: "Görev üzerindeki gelişmelerden haberdar ol"
    },
    taskSubscriptionActionButtonUnsubscribeTooltip: {
        en: "Unsubscribe",
        tr: "Takibi Bırak"
    },
    taskActivityChecklistStateChecked: {
        en: "Done",
        tr: "Tamamlandı"
    },
    taskActivityChecklistStateUnchecked: {
        en: "Undone",
        tr: "Tamamlanmadı"
    },
    assigneeTaskListName: {
        en: "Listing tasks assigned to '${assigneeName}'",
        tr: "Şu kişiye atanan görevler listeleniyor. '${assigneeName}'"
    },
    taskHasNewUpdates: {
        en: "There has been updates on this task.",
        tr: "Bu görev üzerinde güncellemeler bulunuyor."
    },
    taskHasNewUpdatesRefreshPage: {
        en: "Refresh Page",
        tr: "Sayfayı Yenile"
    },
    taskHasNewUpdatesDismiss: {
        en: "Dismiss",
        tr: "Önemseme"
    },
    newTaskFormWorkspaceAndTeamInfoLabel: {
        en: "You're creating new task under following workspace and team",
        tr: "Görev oluşturduğun çalışma alanı ve ekip"
    },
    newTaskFormWorkspaceAndTeamInfoForPersonalWorkspaceLabel: {
        en: "You're creating new task under following workspace",
        tr: "Görev oluşturduğun çalışma alanı"
    },
    newTaskModalNewTopicButton: {
        en: "New Topic",
        tr: "Yeni Konu"
    },
    newTopicModalTitle: {
        en: "New Topic",
        tr: "Yeni Konu"
    },
    lastActivitiesScreenAllTeamsTitle: {
        en: "All Activities",
        tr: "Tüm Aktiviteler"
    },
    lastActivitiesScreenAllTeamsText: {
        en: "Listing activities from <b>all teams</b>",
        tr: "<b>Tüm ekiplerdeki</b> son aktiviteler listeleniyor"
    },
    lastActivitiesScreenPersonalWorkspaceText: {
        en: "Listing latest activities from <b>all teams</b>",
        tr: "<b>Tüm ekiplerdeki</b> son aktiviteler listeleniyor"
    },
    lastActivitiesScreenFilteredTitle: {
        en: "Team Activities",
        tr: "Ekip Aktiviteleri"
    },
    lastActivitiesScreenFilteredText: {
        en: "Listing activities from team <b>${teamName}</b>",
        tr: "<b>${teamName}</b> ekibindeki son aktiviteler listeleniyor"
    },
    lastActivitiesScreenFilterButton: {
        en: "Filter",
        tr: "Filtrele"
    },
    lastActivitiesScreenClearFilterButton: {
        en: "Clear Filter",
        tr: "Filtreyi Kaldır"
    },
    activityListEmpty: {
        en: "There isn't any activity",
        tr: "Hiçbir aktivite bulunamadı"
    },
    teamPickerModalPickATeam: {
        en: "Pick a team",
        tr: "Bir ekip seçin"
    },
    newTaskFormPersonalWorkspaceSelected: {
        en: "Your Personal Workspace",
        tr: "Kişisel Çalışma Alanın"
    },
    workspacePickerModalTitle: {
        en: "Select Workspace",
        tr: "Çalışma Alanı Seç"
    },
    workspacePickerModalPickAWorkspace: {
        en: "Pick a workspace",
        tr: "Bir çalışma alanı seçin"
    },
    workspacePickerModalPersonalWorkspace: {
        en: "Your Personal Workspace",
        tr: "Kişisel Çalışma Alanın"
    },

    inboxHeaderPersonalWorkspaceSubtitle: {
        en: "Listing your notifications",
        tr: "Bildirimlerin listeleniyor"
    },
    inboxHeaderFilteredTeamSubtitle: {
        en: "Listing your notifications from team&nbsp;<b>${teamName}</b>",
        tr: "<b>${teamName}</b>&nbsp;ekibindeki bildirimlerin listeleniyor"
    },
    inboxHeaderAllTeamsSubtitle: {
        en: "Listing your notifications from&nbsp;<b>all teams</b>",
        tr: "<b>Tüm ekiplerdeki</b>&nbsp;bildirimlerin listeleniyor"
    },
    inboxScreenFilterButton: {
        en: "Filter",
        tr: "Filtrele"
    },
    inboxScreenClearFilterButton: {
        en: "Clear Filter",
        tr: "Filtreyi Kaldır"
    },
    assignedToMeScreenBreadcrumbLabel: {
        en: "Assigned to me",
        tr: "Bana Atananlar"
    },
    lastActivitiesScreenBreadcrumbLabel: {
        en: "Last Activities",
        tr: "Son Aktiviteler"
    },
    workspaceSettingsPageWorkspaceInfoTab: {
        en: "Info",
        tr: "Genel Bilgiler"
    },
    userProfilePersonalInfoTitle: {
        en: "Personal Info",
        tr: "Kişisel Bilgiler"
    },
    sideMenuTaskBoardsNoTaskBoardExists: {
        en: "There isn't any task board.",
        tr: "Hiçbir görev panosu bulunamadı."
    },
    newTaskBoardModalTitle: {
        en: "New Task Board",
        tr: "Yeni Görev Panosu"
    },
    newTaskListFormWorkspaceAndTeamInfoForPersonalWorkspaceLabel: {
        en: "You're creating new task board under following workspace",
        tr: "Görev panosu oluşturduğun çalışma alanı"
    },
    newTaskListFormWorkspaceAndTeamInfoLabel: {
        en: "You're creating new task board under following workspace and team",
        tr: "Görev panosu oluşturduğun çalışma alanı ve ekip"
    },
    newTaskListFormPersonalWorkspaceSelected: {
        en: "Your Personal Workspace",
        tr: "Kişisel Çalışma Alanın"
    },
    newTaskListModalTaskListTitle: {
        en: "Title",
        tr: "Başlık"
    },
    newTaskListModalTaskListDueDate: {
        en: "Add Due date",
        tr: "Son Tarih Ekle"
    },
    newTaskListModalCancel: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    newTaskListModalCreate: {
        en: "Create Task Board",
        tr: "Görev Panosu Oluştur"
    },
    sideMenuTeamTaskListsShowMore: {
        en: "...${number} more board(s)",
        tr: "...${number} pano daha"
    },
    taskBoardListScreenBreadcrumbLabel: {
        en: "Task Board",
        tr: "Görev Panosu"
    },
    taskBoardsListTitle: {
        en: "Boards",
        tr: "Panolar"
    },
    taskBoardsListEmptyLabel: {
        en: "There isn't any task board. You can group your tasks, assign deadlines and order them in boards.",
        tr: "Herhangi bir görev panosu bulunamadı. Panolar ile görevlerinizi gruplandırabilir, son tarih atayabilir ve sıralandırabilirsiniz."
    },
    taskBoardsListEmptyButton: {
        en: "Create New Board",
        tr: "Yeni Pano Oluştur"
    },
    taskBoardNoTasksYetLabel: {
        en: "No tasks on this board yet.",
        tr: "Bu panoda henüz görev yok."
    },
    taskBoardNoTasksYetCreateTaskButton: {
        en: "Create a task",
        tr: "Görev oluştur"
    },
    taskBoardNoTasksMatchFilterLabel: {
        en: "No tasks on this board match the filter.",
        tr: "Bu panoda filtreye uyan görev yok."
    },
    taskBoardIsClosed: {
        en: "This task board is closed.",
        tr: "Pano kapalı."
    },
    taskBoardRemainingDaysLabelDateInDays: {
        en: "${num} days remain",
        tr: "${num} gün kaldı"
    },
    taskBoardDeadlineTomorrow: {
        en: "Deadline is tomorrow",
        tr: "Son tarih yarın"
    },
    taskBoardDueDatePast: {
        en: "The deadline expired ${num} day(s) ago",
        tr: "${num} gün önce süresi doldu"
    },
    taskBoardDueDateToday: {
        en: "Due date is today",
        tr: "Son tarih bugün"
    },
    taskBoardAssignDueDate: {
        en: "Due Date",
        tr: "Son Tarih"
    },
    taskBoardChangeTitleModalTitle: {
        en: "Update Title",
        tr: "Başlığı Güncelle"
    },
    taskBoardChangeTitleModalInfoText: {
        en: "Please provide an another title for task board.",
        tr: "Görev panosu için yeni bir başlık girin."
    },
    taskBoardItemRemoveElementTooltip: {
        en: "Remove from board",
        tr: "Panodan kaldır"
    },
    taskBoardEntryDeleteAreYouSureTitle: {
        en: "Remove from board",
        tr: "Panodan kaldır"
    },
    taskBoardEntryDeleteAreYouSureText: {
        en: "Are you sure to remove this task from board? You can always add this task to any board you like.",
        tr: "Bu görevi panodan kaldırmak istediğine emin misin? Görevi daha sonra tekrar panoya ekleyebilirsin."
    },
    taskBoardEntryDeleteAreYouSureConfirmLabel: {
        en: "Confirm",
        tr: "Onay"
    },
    basicTextInputModalSubmitLabel: {
        en: "Confirm",
        tr: "Devam"
    },
    basicTextInputModalCancelLabel: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    taskTaskBoardModalTitle: {
        en: "Task Boards",
        tr: "Görev Panoları"
    },
    taskTaskBoardModalEmptyState: {
        en: "No task board found",
        tr: "Hiçbir pano bulunamadı"
    },
    taskTaskBoardModalInitialState: {
        en: "To list task boards search with title",
        tr: "Panoları listelemek için başlığı ile ara"
    },
    taskTaskBoardModalFilterPlaceholder: {
        en: "Filter by board name",
        tr: "Pano adına göre filtrele"
    },
    taskBoardsActionButtonTooltip: {
        en: "Add or remove from task board",
        tr: "Panoya ekle/çıkar"
    },
    taskBoardsActionButtonLabel: {
        en: "Boards",
        tr: "Panolar"
    },
    topicPickerModalTitle: {
        en: "Topics",
        tr: "Konular"
    },
    topicPickerModalFilterPlaceholder: {
        en: "Filter by topic name or tag",
        tr: "Konu adı veya etiketine göre filtrele"
    },
    topicPickerModalEmptyState: {
        en: "No topic found",
        tr: "Hiçbir konu bulunamadı"
    },
    topicPickerModalSelectButton: {
        en: "Select",
        tr: "Seç"
    },
    topicPickerModalCancelButton: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    topicPickerModalNoTopic: {
        en: "No topic",
        tr: "Konu yok"
    },
    topicPickerModalSelectedCount: {
        en: "${count} selected",
        tr: "${count} seçili"
    },
    topicPickerModalTaskTopicTitle: {
        en: "Change Task Topic",
        tr: "İşin Konusunu Değiştir"
    },
    newTaskFormPickTopicButtonLabel: {
        en: "Assign a topic",
        tr: "Bir konu ata"
    },
    newTaskFormPickBoardButtonLabel: {
        en: "Add to Board",
        tr: "Panoya Ekle"
    },
    newTaskFormPickProjectAndMilestoneButtonLabel: {
        en: "Project",
        tr: "Proje"
    },
    teamMemberPickerModalTitle: {
        en: "Team Members",
        tr: "Ekip Üyeleri"
    },
    teamMemberPickerModalNoMember: {
        en: "No member",
        tr: "Üye yok"
    },
    teamMemberPickerModalFilterPlaceholder: {
        en: "Filter by username",
        tr: "Kullanıcı adına göre filtrele"
    },
    teamMemberPickerModalEmptyState: {
        en: "No team member found",
        tr: "Hiçbir ekip üyesi bulunamadı"
    },
    teamMemberPickerModalSelectedCount: {
        en: "${count} selected",
        tr: "${count} seçili"
    },
    teamMemberPickerModalSelectButton: {
        en: "Select",
        tr: "Seç"
    },
    teamMemberPickerModalCancelButton: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    newTaskFormPickAssigneeButtonLabel: {
        en: "Assign to someone",
        tr: "Birine ata"
    },
    newTaskFormPickCollaboratorsButtonLabel: {
        en: "Pick collaborators",
        tr: "Ortak çalışanlar"
    },
    newTaskFormPickedCollaboratorsLabel: {
        en: "${count} collaborators",
        tr: "${count} ortak çalışan"
    },
    newTaskFormPickReminderButtonLabel: {
        en: "Add Reminder",
        tr: "Anımsatıcı Ekle"
    },
    newTaskFormReminderAssignedDateRemoved: {
        en: "The reminder on the assigned date was removed because the task has no assigned date.",
        tr: "Görevin planlanan tarihi olmadığı için planlanan tarih anımsatıcısı kaldırıldı."
    },
    newTaskFormReminderDueDateRemoved: {
        en: "The reminder on the due date was removed because the task has no due date.",
        tr: "Görevin son tarihi olmadığı için son tarih anımsatıcısı kaldırıldı."
    },
    newTaskFormPickAssignedDateButtonLabel: {
        en: "Pick assigned date",
        tr: "Planlanan tarih seç"
    },
    newTaskFormPickDueDateButtonLabel: {
        en: "Pick due date",
        tr: "Son tarih seç"
    },
    taskFilterTopicFilterButtonEmpty: {
        en: "Topic",
        tr: "Konu"
    },
    taskFilterTopicFilterButtonSelected: {
        en: "${count} Topic(s)",
        tr: "${count} Konu"
    },
    taskFilterOwnerFilterButtonEmpty: {
        en: "Owner",
        tr: "Bildiren"
    },
    taskFilterOwnerFilterButtonSingleSelection: {
        en: "Owner: ",
        tr: "Bildiren: "
    },
    taskFilterOwnerFilterButtonSelected: {
        en: "${count} Owners",
        tr: "${count} Bildiren Kişi"
    },
    taskFilterAssigneeFilterButtonEmpty: {
        en: "Assignee",
        tr: "Atanan"
    },
    taskFilterAssigneeFilterButtonSingleSelection: {
        en: "Assignee: ",
        tr: "Atanan: "
    },
    taskFilterAssigneeFilterButtonSelected: {
        en: "${count} Assignees",
        tr: "${count} Atanan"
    },
    taskFilterCollaboratorFilterButtonEmpty: {
        en: "Collaborator",
        tr: "Ortak çalışan"
    },
    taskFilterCollaboratorFilterButtonSingleSelection: {
        en: "Collaborator: ",
        tr: "Ortak çalışan: "
    },
    taskFilterCollaboratorFilterButtonSelected: {
        en: "${count} Collaborators",
        tr: "${count} Ortak çalışan"
    },
    teamWorkflowStatusPickerModalTitle: {
        en: "Pick Workflow Status",
        tr: "İş Akış Durumu Seç"
    },
    teamWorkflowStatusPickerModalFilterPlaceholder: {
        en: "Filter by name",
        tr: "Ada göre filtrele"
    },
    teamWorkflowStatusPickerModalEmptyState: {
        en: "No team workflow status found",
        tr: "Hiçbir iş akış durumu bulunamadı"
    },
    teamWorkflowStatusPickerModalSelectButton: {
        en: "Select",
        tr: "Seç"
    },
    teamWorkflowStatusPickerModalCancelButton: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    taskFilterWorkflowStatusFilterButtonEmpty: {
        en: "Status",
        tr: "Durum"
    },
    taskFilterWorkflowStatusFilterButtonSelected: {
        en: "${count} statuses",
        tr: "${count} durum"
    },
    taskFilterWorkflowStateGroupFilterButtonEmpty: {
        en: "Status group",
        tr: "Durum grubu"
    },
    taskFilterWorkflowStateGroupFilterButtonSelected: {
        en: "${count} status groups",
        tr: "${count} durum grubu"
    },
    taskFilterWorkflowStateGroupPickerTitle: {
        en: "Status groups",
        tr: "Durum grupları"
    },
    taskFilterTeamFilterButtonEmpty: {
        en: "Team",
        tr: "Takım"
    },
    taskFilterTeamFilterButtonSelected: {
        en: "${count} teams",
        tr: "${count} takım"
    },
    taskFilterMultipleTeamsTopicPickerSearchPlaceholder: {
        en: "Filter by topic name",
        tr: "Konu adına göre filtrele"
    },
    taskFilterFromDateFilterButtonEmpty: {
        en: "After",
        tr: "Sonra"
    },
    taskFilterToDateFilterButtonEmpty: {
        en: "Before",
        tr: "Önce"
    },
    taskListTitleAndViewTypeListLabel: {
        en: "List",
        tr: "Liste"
    },
    taskListTitleAndViewTypeStatusColumnsLabel: {
        en: "Status",
        tr: "Durum"
    },
    taskBoardLockButtonTooltip_OPEN: {
        en: "Lock board",
        tr: "Panoyu kapat"
    },
    taskBoardLockButtonTooltip_CLOSED: {
        en: "Unlock board",
        tr: "Panoyu aç"
    },
    taskBoardSearchTaskButtonTooltip: {
        en: "Add Task",
        tr: "Görev Ekle"
    },
    taskBoardCreateTaskButtonTooltip: {
        en: "Create Task",
        tr: "Görev Oluştur"
    },
    taskBoardGoToButtonTooltip: {
        en: "Go to board",
        tr: "Panoya git"
    },
    taskBoardPickColorButtonTooltip: {
        en: "Pick color for board",
        tr: "Renk Seç"
    },
    activeTasksPageTitle: {
        en: "Active Tasks",
        tr: "Aktif Görevler"
    },
    archivedTasksPageTitle: {
        en: "Archived Tasks",
        tr: "Arşivlenmiş Görevler"
    },
    backlogTasksPageTitle: {
        en: "Backlogged Tasks",
        tr: "Geri Plandaki Görevler"
    },
    quickFilterBarAll: {
        en: "All",
        tr: "Tümü"
    },
    quickFilterBarThisWeek: {
        en: "This Week",
        tr: "Bu Hafta"
    },
    quickFilterBarThisMonth: {
        en: "This Month",
        tr: "Bu Ay"
    },
    quickFilterBarActive: {
        en: "Active",
        tr: "Aktif"
    },
    quickFilterBarUndone: {
        en: "Undone",
        tr: "Tamamlanmamış"
    },
    quickFilterBarArchived: {
        en: "Archive",
        tr: "Arşiv"
    },
    quickFilterBarBacklog: {
        en: "Backlog",
        tr: "Geri Plan"
    },
    quickFilterBarAssignedToMe: {
        en: "Assigned to me",
        tr: "Bana atanan"
    },
    quickFilterBarClearAll: {
        en: "Clear",
        tr: "Temizle"
    },
    sideMenuYourTeamsTitle: {
        en: "Your Teams",
        tr: "Ekiplerin"
    },
    sideMenuArchivedTeamsTitle: {
        en: "Archived Teams (${n})",
        tr: "Arşivlenmiş Ekipler (${n})"
    },
    sideMenuTeamActionButtonLabelTasks: {
        en: "Tasks",
        tr: "Görevler"
    },
    sideMenuTeamActionButtonLabelFeed: {
        en: "Feed",
        tr: "Akış"
    },
    sideMenuTeamActionButtonLabelFiles: {
        en: "Files",
        tr: "Dosyalar"
    },
    sideMenuTeamActionButtonLabelBoards: {
        en: "Boards",
        tr: "Panolar"
    },
    sideMenuTeamActionButtonLabelBoardsNew: {
        en: "New Board",
        tr: "Yeni Pano"
    },
    sideMenuTeamActionButtonLabelTopics: {
        en: "Topics",
        tr: "Konular"
    },
    sideMenuTeamTopicListsShowMore: {
        en: "...${number} more topic(s)",
        tr: "...${number} konu daha"
    },
    tasksScreenBreadcrumbLabel: {
        en: "Tasks",
        tr: "Görevler"
    },
    boardPickerModalTitle: {
        en: "Boards",
        tr: "Panolar"
    },
    boardPickerModalFilterPlaceholder: {
        en: "Filter by board name",
        tr: "Pano adına göre filtrele"
    },
    boardPickerModalEmptyState: {
        en: "No task board found",
        tr: "Hiçbir pano bulunamadı"
    },
    homescreenActionBarPricing: {
        en: "Pricing",
        tr: "Fiyatlandırma"
    },
    homescreenActionBarTerms: {
        en: "Terms & Conditions",
        tr: "Şartlar ve Koşullar"
    },
    homescreenActionBarSource: {
        en: "Self Host",
        tr: "Self Host"
    },
    homescreenHeroTitleLine1: {
        en: "Your data belongs to you.",
        tr: "Verinizin kontrolü sizde."
    },
    homescreenHeroTitleLine2: {
        en: "",
        tr: ""
    },
    homescreenHeroText: {
        en: "Jinear is a project management suite, tasks, calendar, team chat, and file storage, that runs on your own server. You control the data.",
        tr: "Jinear; görevler, takvim, ekip sohbeti ve dosya depolama özelliklerine sahip bir proje yönetim paketidir. Kendi sunucunuzda çalışır. Veriler sizin kontrolünüzdedir."
    },
    pricingScreenHeroTitleLine1: {
        en: "Powerful features,",
        tr: "Güçlü özellikler,"
    },
    pricingScreenHeroTitleLine2: {
        en: "simple pricing",
        tr: "basit fiyatlandırma"
    },
    pricingScreenHeroText: {
        en: "Stop the per-user tax. Get unlimited projects and collaborative workspaces for a single flat fee. Scale your team without scaling your bill.",
        tr: "Kullanıcı başına ödenen ek maliyetlere son verin. Tek bir sabit fiyatla sınırsız proje ve çalışma alanına sahip olun. Faturanızın değil, ekibinizin büyümesine odaklanın."
    },
    homescreenSelfHostText: {
        en: "Host Your Own Jinear Instance!",
        tr: "Kendi sunucunuz üzerinde Jinear'ı kullanın!"
    },
    homescreenGoToApp: {
        en: "Go to App",
        tr: "Uygulamaya Git"
    },
    homescreenLogin: {
        en: "Login",
        tr: "Giriş Yap"
    },
    homescreenRegister: {
        en: "Create an account",
        tr: "Hesap Oluştur"
    },
    homescreenCardTitle_Calendar: {
        en: "Calendar and tasks. No bullshit",
        tr: "Görevler ve takvim"
    },
    homescreenCardText_Calendar: {
        en: "Stop mocking around. You don't need fancy graphs and charts, you need to get shit done. Here's simple calendar and your tasks.",
        tr: "Süslü grafikler ve tablolara ihtiyacın yok, işlerin hallolmasına ihtiyacın var. İşte sade bir takvim ve görevlerin."
    },
    homescreenCardTitle_NewTask: {
        en: "What needs to be done?",
        tr: "Hangi işin yapılması gerek?"
    },
    homescreenCardText_NewTask: {
        en: "You don't need to fill something like tax return form to plan your next meeting. With little patience you will be able to teach your grandma to plan next sprint.",
        tr: "Bir sonraki haftanı planlamak için vergi iade formu gibi bir şey doldurmana gerek yok. Biraz sabırla babaannene bile sonraki sprinti planlatabilirsin."
    },
    homescreenCardTitle_Reminder: {
        en: "Remember the milk!",
        tr: "Unutma"
    },
    homescreenCardText_Reminder: {
        en: "You keep forgetting tasks? You want us to remind you what to do? Say no more you piece of irresponsible shit. We'll spam you with email and notifications.",
        tr: "Görevleri sürekli unutuyor musun? Sana ne yapman gerektiğini hatırlatmamızı mı istiyorsun? Tamamdır. Seni e-posta ve bildirim yağmuruna tutacağız."
    },
    homescreenCardTitle_CollabWorkspace: {
        en: "Team up",
        tr: "İşler Birlikte Kolay"
    },
    homescreenCardText_CollabWorkspace: {
        en: "Create a collaborative workspace. Close tasks with your team.",
        tr: "Kolektif bir çalışma alanı oluştur. Görevleri takımın ile birlikte tamamla."
    },
    homescreenCardTitle_Boards: {
        en: "Set goals with Boards!",
        tr: "Panolar yardımıyla hedefler koy!"
    },
    homescreenCardText_Boards: {
        en: "Focus your team on what work should be done next with deadline.",
        tr: "Takımın sonraki aşamada neye odaklanması gerektiğini son tarih atayarak belirle."
    },
    homescreenCardTitle_Task: {
        en: "Don't need fancy words",
        tr: "Laf salatasına gerek yok"
    },
    homescreenCardText_Task: {
        en: "Create and control your tasks. Link them together, assign somebody, track and subscribe to task activity or add a checklist. Simple.",
        tr: "Görevler oluşturun ve kontrol edin. Görevleri birbirine bağlayın, birine atayın, aktiviteleri takip edin veya bir checklist ekleyin. Gayet basit."
    },
    taskDetailMediaTitle: {
        en: "Attachments",
        tr: "Ekler"
    },
    taskDetailMediaAddMedia: {
        en: "Add attachment",
        tr: "Dosya ekle"
    },
    taskDetailMediaUploading: {
        en: "Uploading...",
        tr: "Yükleniyor..."
    },
    taskDetailMediaDeleteMedia: {
        en: "Delete",
        tr: "Sil"
    },
    taskDetailMediaDeleteMediaAreYouSureTitle: {
        en: "Delete Attachment",
        tr: "Dosyayı Sil"
    },
    taskDetailMediaDeleteMediaAreYouSureText: {
        en: "Are you sure to delete attachment? This action can not be undone!",
        tr: "Dosyayı silmek istediğinizden emin misiniz? Bu işlem geri alınamaz!"
    },
    taskDetailMediaDeleteMediaAreYouSureConfirmLabel: {
        en: "Delete",
        tr: "Sil"
    },
    taskDetailMediaToggleVisibility_PUBLIC: {
        en: "Make non accessible without login",
        tr: "Giriş yapmadan erişilemez yap"
    },
    taskDetailMediaToggleVisibility_PRIVATE: {
        en: "Make public to internet",
        tr: "İnternete açık hale getir"
    },
    taskDetailMediaToggleVisibility_TEMP_PUBLIC: {
        en: "Make non accessible without login",
        tr: "Giriş yapmadan erişilemez yap"
    },
    taskDetailMediaToastUrlCopiedToClipboard: {
        en: "Link copied to clipboard",
        tr: "Link panoya kopyalandı"
    },
    taskDetailMediaShareTitle: {
        en: "Here's the file from my Jinear workspace",
        tr: "İşte Jinear çalışma alanımdan bir dosya"
    },
    taskDetailMediaCannotSharePublicly: {
        en: "File can not be shared publicly",
        tr: "Dosya herkese açık bir şekilde paylaşılamaz"
    },
    taskDetailMediaListEmpty: {
        en: "There isn't any attachments.",
        tr: "Herhangi bir ek bulunmuyor."
    },
    apiFileTooLargeError: {
        en: "File is too large. Maximum file size is 32Mb",
        tr: "Dosya maksimum boyutun üzerinde. Maksimum dosya boyutu 32Mb"
    },
    teamFilesScreenBreadcrumbTitle: {
        en: "Team Files",
        tr: "Ekip Dosyaları"
    },
    teamFilesListTitle: {
        en: "Attachments",
        tr: "Ekler"
    },
    teamFilesListEmptyLabel: {
        en: "There isn't any files.",
        tr: "Herhangi bir dosya bulunamadı."
    },
    pricingPageStickerTitle: {
        en: "IT'S FREE",
        tr: "TAMAMEN ÜCRETSİZ"
    },
    pricingPageStickerText: {
        en: "All of the features are free during our beta. Than it's 49.99$ for collabrative workspaces with unlimited everything. <br><br>  Personal spaces stay free for ever.",
        tr: "Tüm özellikler beta sürecinde ücretsiz. Sonrasında  kolektif çalısma alanları için tüm özellikler sınırlama olmadan aylık 49.99$. <br><br> Kisisel çalısma alanları sonsuza kadar ücretsiz."
    },
    pricingPageGoBack: {
        en: "Return to home",
        tr: "Anasayfaya dön"
    },
    notificationPermission_denied: {
        en: "Denied",
        tr: "Reddedildi"
    },
    notificationPermission_granted: {
        en: "Granted",
        tr: "İzin verildi"
    },
    notificationPermission_default: {
        en: "Not decided",
        tr: "Karar verilmedi"
    },
    notificationPermission_not_supported: {
        en: "Not supported",
        tr: "Desteklenmiyor"
    },
    workspaceInfoTabWorkspaceType_Personal: {
        en: "Personal Workspace",
        tr: "Kişisel Çalışma Alanı"
    },
    workspaceInfoTabWorkspaceType_Personal_detail: {
        en: "Your personal use only. You cannot invite others.",
        tr: "Size özel, diğer kullanıcılar davet edilemez."
    },
    workspaceInfoTabWorkspaceType_Collaborative_BASIC: {
        en: "Basic Collaborative Workspace",
        tr: "Basit Ortak Çalışma Alanı"
    },
    workspaceInfoTabWorkspaceType_Collaborative_BASIC_detail: {
        en: "Work with up to 2 people. File sharing not allowed.",
        tr: "2 Kişiye kadar birlikte çalışılabilir. Dosya paylaşımı yapılamaz."
    },
    workspaceInfoTabWorkspaceType_Collaborative_PRO: {
        en: "Professional Collaborative Workspace",
        tr: "Profesyonel Ortak Çalışma Alanı"
    },
    workspaceInfoTabWorkspaceType_Collaborative_PRO_detail: {
        en: "Invite as many people you want. Share your files.",
        tr: "İstediğiniz kadar kişiyi çalışma alanına ekleyin. Dosya paylaşımı yapılabilir."
    },
    workspaceTierUpgradeButton: {
        en: "Upgrade Your Plan",
        tr: "Planı Yükselt"
    },
    upgradeWorkspaceTierModalTitle: {
        en: "Upgrade Your Plan",
        tr: "Planı Yükselt"
    },
    upgradeWorkspaceTierModalText: {
        en: "Upgrade workspace to add <span class='workspace-tier-upgrade-highlight'>unlimited users</span> to to your workspace and <span class='workspace-tier-upgrade-highlight'>share files</span> with <span class='workspace-tier-upgrade-highlight'>unlimited file storage</span>.  First-in-line <span class='workspace-tier-upgrade-highlight'>Priority support usually within 24 hours</span>.",
        tr: "Çalışma alanı planını yükseltin, çalışma alanına <span class='workspace-tier-upgrade-highlight'>sınırsız sayıda kullanıcı</span> ekleyin, <span class='workspace-tier-upgrade-highlight'>sınırsız sayıda dosya paylaşımı</span> yapın. <span class='workspace-tier-upgrade-highlight'>Genellikle 24 saat içerisinde Öncelikli destek</span> alın."
    },
    upgradeWorkspaceTierModalAppliesToWorkspaceText: {
        en: "This applies only the workspace above. Features specified will be applied to this workspace and teams under it.",
        tr: "Bu işlem yukarıdaki çalışma alanı için geçerlidir. Çalışma alanı ve altındaki takımlarda belirtilen özellikler aktif olacaktır."
    },
    upgradeWorkspaceTierModalAutoRenewsText: {
        en: "Auto renews. Cancel anytime.",
        tr: "Otomatik yenilenir. İstediğiniz zaman iptal edebilirsiniz."
    },
    upgradeWorkspaceTierButtonMonthly: {
        en: "${price} per month",
        tr: "Aylık ${price}"
    },
    upgradeWorkspaceTierButtonYearly: {
        en: "${price} per year (2 Month Free)",
        tr: "Yıllık ${price} (2 Ay ücretsiz)"
    },
    upgradeWorkspaceTierSuccess: {
        en: "We successfully received your purchase. Your workspace will be updated in a moment.",
        tr: "Satın alma başarılı. Çalışma alanın kısa süre içerisinde güncellenecek."
    },
    subscriptionReceiptUrlButtonLabel: {
        en: "Receipt",
        tr: "Fatura"
    },
    subscriptionNextBillingDate: {
        en: "Next billing date is ${date}",
        tr: "Bir sonraki fatura tarihi ${date}"
    },
    subscriptionUpdate: {
        en: "Update payment method",
        tr: "Ödeme yöntemini değiştir"
    },
    subscriptionCancel: {
        en: "Cancel subscription",
        tr: "Aboneliği iptal et"
    },
    billingTitle: {
        en: "Billing",
        tr: "Faturalandırma"
    },
    subscriptionCancelsAfter: {
        en: "Subscription canceled. You can use your plan until ${date}",
        tr: "Abonelik sonlandırıldı. Planınızı ${date} tarihine kadar kullanabilirsiniz."
    },
    subscriptionPastPayments: {
        en: "Payments",
        tr: "Geçmiş Ödemeler"
    },
    termsPageGoBack: {
        en: "Return to home",
        tr: "Anasayfaya dön"
    },
    newChangesExistsToastTitle: {
        en: "New Activities Exists",
        tr: "Yeni Aktiviteler Bulunuyor"
    },
    newChangesExistsToastBody: {
        en: "Go to activities page to see latest activities on workspace.",
        tr: "Çalışma alanındaki son aktiviteleri görmek için son aktiviteler ekranına gidin."
    },
    foregroundNotificationDefaultButtonLabel: {
        en: "Continue",
        tr: "Devam"
    },
    foregroundNotificationDefaultCloseButtonLabel: {
        en: "Close",
        tr: "Kapat"
    },
    taskTitleChangeModalTitle: {
        en: "Update Title",
        tr: "Başlığı Güncelle"
    },
    taskTitleChangeModalInfoText: {
        en: "Please provide an another title for task.",
        tr: "Görev için yeni bir başlık girin."
    },
    pricePageBasicPlan: {
        en: "Free",
        tr: "Ücretsiz"
    },
    pricesPageBasicFeature_UnlimitedTasks: {
        en: "Unlimited tasks",
        tr: "Sınırsız görev"
    },
    pricesPageBasicFeature_UnlimitedLabels: {
        en: "Unlimited labels",
        tr: "Sınırsız etiket"
    },
    pricesPageBasicFeature_UnlimitedChecklist: {
        en: "Unlimited checklists",
        tr: "Sınırsız kontrol listesi"
    },
    pricesPageBasicFeature_UnlimitedBoards: {
        en: "Unlimited boards",
        tr: "Sınırsız pano"
    },
    pricesPageBasicFeature_Calendar: {
        en: "Built in calendar",
        tr: "Entegre takvim"
    },
    pricesPageBasicFeature_Reminders: {
        en: "Set up reminders about your tasks",
        tr: "Görevleriniz için anımsatıcılar oluşturun"
    },
    pricesPageBasicFeature_GoogleCalendar: {
        en: "Google calendar integration.",
        tr: "Google takvim entegrasyonu"
    },
    pricesPageBasicFeature_ProjectManagement: {
        en: "Unlimited projects ",
        tr: "Sınırsız proje"
    },
    pricesPageBasicFeature_collaborative: {
        en: "Create collaborative workspaces and work with up to 2 people.",
        tr: "Kolektif çalışma alanları yaratarak 2 Kişiye kadar birlikte çalışın."
    },
    pricesPageBasicFeature_Features: {
        en: "Features included: ",
        tr: "Dahili özellikler: "
    },
    pricesPageBasicPrice: {
        en: "Free",
        tr: "Ücretsiz"
    },
    pricesPageBasicDescription: {
        en: "For individuals and small teams just getting started.",
        tr: "Yeni başlayan bireyler ve küçük takımlar için."
    },
    pricesPageProDescription: {
        en: "For growing teams that need more power and collaboration.",
        tr: "Gelişmiş özelliklere ve iş birliği araçlarına ihtiyaç duyan büyüyen takımlar için."
    },
    pricesPageProFeature_AnythingFromFree: {
        en: "Every feature from free plan, and: ",
        tr: "Başlangıç paketindeki herşey ve ek olarak: "
    },
    pricesPageProFeature_collaborative: {
        en: "Add as many people as you need to your collaborative workspace.",
        tr: "Kolektif çalışma alanına istediğiniz kadar kişi ekleyin."
    },
    pricesPageProFeature_fixedPrices: {
        en: "Fixed prices, no absurd per user charges.",
        tr: "Sabitlenmiş fiyatlandırma, kişi başı absürt ücretlendirmeler yok."
    },
    pricesPageProFeature_team_task_visibility: {
        en: "Increased task visibility settings.",
        tr: "Arttırılmış görev görüntüleme izinlerine erişin."
    },
    pricesPageProFeature_team_task_visibility_description: {
        en: "You can set task visiblity to only task owners & assignees on teams that handles sensitive jobs.",
        tr: "Hassas işleri yöneten takımlarda, görev görünürlüğünü sadece görev sahiplerinin ve atanmış kişilerin görebilmesini sağlayın."
    },
    pricesPageProFeature_file: {
        en: "Attach files to your tasks.",
        tr: "Görevlerinize dosya ekleyin."
    },
    pricesPageProFeature_unlimitedFileStorage: {
        en: "200 GB file storage.",
        tr: "200 GB dosya saklama alanı."
    },
    pricesPageProFeature_UnlimitedSupport: {
        en: "Priority support (Usually within 24 hours)",
        tr: "Öncelikli destek alın (Genellile 24 saat içerisinde)."
    },
    pricesPageProFeature_ProjectBoards: {
        en: "Unlimited project feeds that you can host under your own domain.",
        tr: "Sınırsız proje akışı oluşturun. Proje akışlarınızı kendi alan adınız altında yayınlayın."
    },
    pricesPageProFeature_ProjectBoards_Example: {
        en: "Checkout <a href='https://forum.jinear.co' target='_blank'>Jinear Updates</a> or <a href='https://cgdstnc.com' target='_blank'>an example personal blog</a> for example.",
        tr: "Örnek olması için şu iki bağlantıyı ziyaret edebilirsiniz. <a href='https://forum.jinear.co' target='_blank'>Jinear Güncellemeleri</a> veya <a href='https://cgdstnc.com' target='_blank'>örnek bir kişisel blog</a>"
    },
    pricesPageProFeature_1to1Onboarding: {
        en: "1:1 onboarding tour.",
        tr: "Uygulamaya dahil olma sürecinizde 1'e 1 görüşme ile destek."
    },
    pricesPageProFeature_additionalToBasicPlanText: {
        en: "Everything in free plan...",
        tr: "Basic plandaki herşeye ek olarak..."
    },
    pricesPageSelfHostFeature_additionalToProPlanText: {
        en: "Everything in pro plan...",
        tr: "Pro plandaki herşeye ek olarak..."
    },
    pricesPageProFeature_subscriptionsAppliesOnlySingleWorkspaceText: {
        en: "* Each workspace has it's own plan. Upgrading a workspace to pro plan only affects itself.",
        tr: "* Her bir çalışma alanı kendi planına sahiptir. Bir çalışma alanını 'Pro' plana yükseltmek yanlızca o çalışma alanını etkiler. Diğer çalışma alanlarına belirtilen özellikler gelmez."
    },
    pricesPageProFeature_singleFileSizeLimit: {
        en: "* While there is 100 GB limit to file storage, currently, the size of each single file can be a maximum of 32MB.",
        tr: "* Toplam yüklenebilecek dosya limiti 100 GB olmasina rağmen şu anda her bir tekil dosyanın boyutu maksimum 32MB olabilir."
    },
    pricesPageSelfHostDescription: {
        en: "For teams that want maximum control and privacy.",
        tr: "Maksimum kontrol ve gizlilik isteyen ekipler için."
    },
    pricesPageSelfHostFeature_Own: {
        en: "Self host your Jinear instance.",
        tr: "Jinear'ı kendi sunucunuza kurun."
    },
    pricesPageSelfHostFeature_Privacy: {
        en: "Best for regulated fields.",
        tr: "Regülatif kısıtlamalara takılmayın."
    },
    pricesPageSelfHostFeature_EasyInstall: {
        en: "Easy install. Follow instructions, edit couple of config files and run docker compose file.",
        tr: "Kolay kurulum. Yönergeleri izleyin ve docker compose dosyasını çalıştırın."
    },
    pricesPageSelfHostFeature_RequiresExpertise: {
        en: "* You manage your own server. Requires at least a little technical knowledge.",
        tr: "* Kendi sunucunuzu yönetirsiniz. En azından biraz teknik bilgi gerektirir."
    },
    pricesPageSelfHostFeature_RenewLicencePrice: {
        en: "${price} Renewing existing licence",
        tr: "${price} Lisans yenileme"
    },
    pricesPageSelfHostFeature_GoToRepo: {
        en: "Go to repo",
        tr: "Repo'ya Git"
    },
    pricingPageTitle: {
        en: "Pricing & Plans",
        tr: "Planlar ve Fiyatlandırma"
    },
    pricingPageCompareJinearText: {
        en: "Everything you need for your entire business. Just <mark style={{ wordBreak: \"keep-all\", whiteSpace: \"nowrap\" }}> $24.90 flat.</mark> Unlimited Users.",
        tr: "İşinizin ihtiyacı olan herşey. Yanlızca <mark style={{ wordBreak: \"keep-all\", whiteSpace: \"nowrap\" }}> $24.90</mark> Sabit fiyat. Sınırsız kullanıcı.",
    },
    pricingPageComparePerMonthPerUserText: {
        en: "${price}+/month per user",
        tr: "Kullanıcı başına her ay ${price}",
    },
    pricingPageCompareTotalText: {
        en: "Total",
        tr: "Toplam",
    },
    pricingPageCompareTenUsersText: {
        en: "For a team of 10, that’s $330/mo",
        tr: "10 Kişilik bir takım için aylık yaklaşık $330.",
    },
    calendarViewTypeSegment_Month: {
        en: "Month",
        tr: "Ay"
    },
    calendarViewTypeSegment_Day: {
        en: "Day",
        tr: "Gün"
    },
    calendarViewTypeSegment_2Day: {
        en: "2 Day",
        tr: "2 Gün"
    },
    calendarViewTypeSegment_Week: {
        en: "Week",
        tr: "Hafta"
    },
    calendarWeekViewAllDayLabel: {
        en: "All Day",
        tr: "Tüm Gün"
    },
    taskCommentsTitle: {
        en: "Comments",
        tr: "Yorumlar"
    },
    taskCommentsInputPlaceholder: {
        en: "Leave a comment",
        tr: "Bir yorum bırakın"
    },
    taskCommentsCommentSubmit: {
        en: "Submit",
        tr: "Gönder"
    },
    taskCommentsCommentCancel: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    taskCommentsCommentHeaderText: {
        en: "added a comment",
        tr: "bir yorum ekledi"
    },
    taskCommentDelete: {
        en: "Delete",
        tr: "Sil"
    },
    deleteCommentAreYouSureTitle: {
        en: "Delete Comment",
        tr: "Yorumu Sil"
    },
    deleteCommentAreYouSureText: {
        en: "Are you sure to delete this comment?",
        tr: "Bu yorumu silmek istediğinize emin misiniz?"
    },
    deleteCommentAreYouSureDeleteButton: {
        en: "Delete",
        tr: "Sil"
    },
    commentThisCommentDeleted: {
        en: "Comment deleted by user.",
        tr: "Kullanıcı tarafından bu yorum silinmiş."
    },
    commentLastUpdateDate: {
        en: "Last update ",
        tr: "Son güncelleme "
    },
    taskCommentReply: {
        en: "Reply",
        tr: "Alıntıla"
    },
    taskCommentCreateDate: {
        en: "Initialized at ",
        tr: "Oluşturma "
    },
    taskCommentUpdateDate: {
        en: "Updated at ",
        tr: "Güncelleme "
    },
    taskCommentQuote: {
        en: "Quote",
        tr: "Alıntı"
    },
    taskCommentListEmpty: {
        en: "There isn't any comments about this task.",
        tr: "İlk yorum yapan siz olun"
    },
    datePickerButtonPickFutureDate: {
        en: "Please pick future date",
        tr: "Gelecek tarih seçin"
    },
    datePickerButtonPickPastDate: {
        en: "Please pick past date",
        tr: "Daha geri bir tarih seçin"
    },
    mainFeaturesMenuLabelTasks: {
        en: "Tasks",
        tr: "Görevler"
    },
    mainFeaturesMenuLabelFiles: {
        en: "Files",
        tr: "Dosyalar"
    },
    mainFeaturesMenuLabelNotes: {
        en: "Notes",
        tr: "Notlar"
    },
    mainFeaturesMenuLabelCalendar: {
        en: "Calendar",
        tr: "Takvim"
    },
    mainFeaturesMenuLabelNotifications: {
        en: "Notifications",
        tr: "Bildirimler"
    },
    mainFeaturesMenuLabelLastActivities: {
        en: "Updates",
        tr: "Son Aktiviteler"
    },
    mainFeaturesMenuLabelThisWeek: {
        en: "This Week",
        tr: "Bu Hafta"
    },
    mainFeaturesMenuLabelSearch: {
        en: "Search",
        tr: "Ara"
    },
    mainFeaturesMenuLabelAssignedToMe: {
        en: "Assignments",
        tr: "Bana Atananlar"
    },
    mainFeaturesMenuLabelAllTasks: {
        en: "All Tasks",
        tr: "Tüm Görevler"
    },
    allTasksScreenTitle: {
        en: "All Tasks",
        tr: "Tüm Görevler"
    },
    assignmentsScreenTitle: {
        en: "Assignments",
        tr: "Bana Atananlar"
    },
    allTasksScreenSubtitle: {
        en: "Listing tasks from ${teamScope}",
        tr: "${teamScope} görevler listeleniyor"
    },
    assignmentsScreenSubtitle: {
        en: "Listing tasks assigned to you from ${teamScope}",
        tr: "${teamScope} sana atanan görevler listeleniyor"
    },
    allTasksScreenSubtitleScopeAllTeams: {
        en: "all your teams",
        tr: "Tüm ekiplerindeki"
    },
    allTasksScreenSubtitleScopeSingleTeam: {
        en: "${teamName}",
        tr: "${teamName} ekibindeki"
    },
    allTasksScreenSubtitleScopeMultipleTeams: {
        en: "${count} teams",
        tr: "${count} ekipteki"
    },
    mainFeaturesMenuLabelConversations: {
        en: "Messages",
        tr: "Sohbetler"
    },
    mainFeaturesMenuLabelMore: {
        en: "More",
        tr: "Daha Fazla"
    },
    tasksLayoutSideMenuCollapsedLabel: {
        en: "Menu",
        tr: "Menü"
    },
    homeScreenLoadingWorkspaceText: {
        en: "Workspace is loading.",
        tr: "Çalışma alanı yükleniyor."
    },
    accountProfileModalTitle: {
        en: "Profile",
        tr: "Profil"
    },
    workspaceInfoListItemChangeWorkspace: {
        en: "Switch",
        tr: "Git"
    },
    workspaceInfoListItemWorkspaceSettings: {
        en: "Settings",
        tr: "Ayarlar"
    },
    workspaceSwitchModalTitle: {
        en: "Switch Workspace",
        tr: "Çalışma Alanını Değiştir"
    },
    workspaceSwitchedToast: {
        en: "Switched to workspace ${title}",
        tr: "${title} çalışma alanına geçildi"
    },
    moreMenuActionModalTitle: {
        en: "More",
        tr: "Daha Fazla"
    },
    workspaceMembersMoreMenuButton: {
        en: "Workspace Members",
        tr: "Çalışma Alanı Üyeleri"
    },
    workspaceSettingsMoreMenuButton: {
        en: "Workspace Settings",
        tr: "Çalışma Alanı Ayarları"
    },
    deviceOfflineModalText: {
        en: "Unable to connect internet",
        tr: "İnternet bağlantınız yok"
    },
    bootOfflineTitle: {
        en: "You're offline",
        tr: "Çevrimdışısınız"
    },
    bootOfflineDescription: {
        en: "Couldn't reach the server. Check your connection and try again.",
        tr: "Sunucuya ulaşılamadı. Bağlantınızı kontrol edip tekrar deneyin."
    },
    bootOfflineRetryButton: {
        en: "Retry",
        tr: "Tekrar dene"
    },
    taskRelatedTaskNoAccess: {
        en: "You don't have access to this task.",
        tr: "Bu göreve erişim yetkiniz bulunmamaktadır."
    },
    teamSettingsScreenTaskVisibilitySectionTitle: {
        en: "Task Visibility",
        tr: "Görev Görünülürlüğü"
    },
    teamSettingsScreenTaskVisibilitySectionDescription: {
        en: "You can set who can list and see tasks.",
        tr: "Görevleri kimlerin listeleyip görüntüleyebileceğini ayarlayabilirsiniz."
    },
    teamSettingsScreenTaskVisibilitySectionSave: {
        en: "Save Changes",
        tr: "Değişiklikleri Kaydet"
    },
    teamTaskVisibility_VISIBLE_TO_ALL_TEAM_MEMBERS: {
        en: "Everyone on team",
        tr: "Takımdaki herkes"
    },
    teamTaskVisibility_OWNER_ASSIGNEE_AND_ADMINS: {
        en: "Owners & Assignees",
        tr: "Oluşturan & Atanan"
    },
    teamTaskVisibilityDetail_VISIBLE_TO_ALL_TEAM_MEMBERS: {
        en: "All team members can list all tasks within this team.",
        tr: "Takımdaki herkes takımdaki görevleri listeleyebilir."
    },
    teamTaskVisibilityDetail_OWNER_ASSIGNEE_AND_ADMINS: {
        en: "Tasks will be visibile to its owners, assignees and team admins.",
        tr: "Görevler yanlızca onları oluşturan, onlarin atandığı kişilerce ve takım yöneticileri tarafından görüntülenebilir."
    },
    genericYouNeedToUpgradePlanText: {
        en: "You need to upgrade your plan to use this feature.",
        tr: "Bu özelliği kullanabilmeniz için planınızı yükseltin."
    },
    loginScreenLoginWithGoogle: {
        en: "Login With Google",
        tr: "Google ile Giriş Yap"
    },
    loginScreenLoginWithApple: {
        en: "Sign in with Apple",
        tr: "Apple ile Giriş Yap"
    },
    workspaceSettingsScreenWorkspaceNameSectionTitle: {
        en: "Workspace Name",
        tr: "Çalışma Alanı Adı"
    },
    workspaceSettingsScreenWorkspaceNameSectionDescription: {
        en: "The name shown for this workspace in menus and lists. Changing it does not change the workspace address or links.",
        tr: "Bu çalışma alanının menülerde ve listelerde görünen adı. Değiştirmek çalışma alanı adresini ve bağlantıları değiştirmez."
    },
    workspaceSettingsScreenWorkspaceNameModalTitle: {
        en: "Rename Workspace",
        tr: "Çalışma Alanını Yeniden Adlandır"
    },
    workspaceSettingsScreenWorkspaceNameModalInfoText: {
        en: "Enter a new name for this workspace.",
        tr: "Bu çalışma alanı için yeni bir isim girin."
    },
    workspaceSettingsScreenWorkspaceNameSectionActionButton: {
        en: "Rename",
        tr: "Yeniden Adlandır"
    },
    workspaceSettingsScreenWorkspaceAddressSectionTitle: {
        en: "Workspace Address",
        tr: "Çalışma Alanı Adresi"
    },
    workspaceSettingsScreenWorkspaceAddressSectionDescription: {
        en: "The address of this workspace. Links to its pages and tasks start with it.",
        tr: "Bu çalışma alanının adresi. Sayfalarının ve görevlerinin bağlantıları bununla başlar."
    },
    workspaceSettingsScreenWorkspaceLogoSectionTitle: {
        en: "Workspace Logo",
        tr: "Çalışma Alanı Logosu"
    },
    workspaceSettingsScreenWorkspaceLogoSectionDescription: {
        en: "Shown in workspace lists and invitations. Click the image to upload a new one.",
        tr: "Çalışma alanı listelerinde ve davetlerde görünür. Yenisini yüklemek için resme tıklayın."
    },
    workspaceSettingsScreenWorkspaceLogoSectionDescriptionReadOnly: {
        en: "Shown in workspace lists and invitations.",
        tr: "Çalışma alanı listelerinde ve davetlerde görünür."
    },
    teamSettingsScreenTeamNameSectionTitle: {
        en: "Team Name",
        tr: "Takım Adı"
    },
    teamSettingsScreenTeamNameSectionDescription: {
        en: "The name shown for this team in menus and lists. Changing it does not change task numbers or links.",
        tr: "Bu takımın menülerde ve listelerde görünen adı. Değiştirmek görev numaralarını ve bağlantıları değiştirmez."
    },
    teamSettingsScreenTeamNameModalTitle: {
        en: "Rename Team",
        tr: "Takımı Yeniden Adlandır"
    },
    teamSettingsScreenTeamNameModalInfoText: {
        en: "Enter a new name for this team.",
        tr: "Bu takım için yeni bir isim girin."
    },
    teamSettingsScreenTeamNameSectionActionButton: {
        en: "Rename",
        tr: "Yeniden Adlandır"
    },
    teamSettingsScreenTeamStateSectionTitle_ARCHIVED: {
        en: "Unarchive Team",
        tr: "Takımı Tekrar Aktifleştir"
    },
    teamSettingsScreenTeamStateSectionDescription_ARCHIVED: {
        en: "You can continue to use this team as before by taking it out of the archive.",
        tr: "Bu takımı arşivden çıkararak eskisi gibi kullanmaya devam edebilirsiniz."
    },
    teamSettingsScreenTeamStateSectionTitle_ACTIVE: {
        en: "Archive Team",
        tr: "Takımı Arşive Kaldır"
    },
    teamSettingsScreenTeamStateSectionDescription_ACTIVE: {
        en: "Archive this team and make it read only.",
        tr: "Bu takımı arşivle ve salt okunur yap."
    },
    teamSettingsScreenTeamStateSectionActionButton_ARCHIVED: {
        en: "Activate",
        tr: "Aktifleştir"
    },
    teamSettingsScreenTeamStateSectionActionButton_ACTIVE: {
        en: "Archive",
        tr: "Arşivle"
    },
    sideMenuAddMailIntegrationLabel: {
        en: "Add Gmail Feed",
        tr: "Gmail Akışı Ekle"
    },
    newMailIntegrationModalTitle: {
        en: "New Gmail Integration",
        tr: "Yeni Gmail Entegrasyonu"
    },
    newMailIntegrationModalLabel: {
        en: "We carefully minimized the scope of access. All requested permissions are necessary for us to list your emails. Your emails are not recorded by Jinear, and they are not used for any data processing purposes.",
        tr: "Erişim kapsamını dikkatlice en aza indirdik. İstenen tüm izinler, maillerinizi listelememiz için gereklidir. Mailleriniz Jinear tarafından kayit altina alınmaz, hiçbir veri işleme için kullanılmazlar."
    },
    newMailIntegrationModalLabelSubtext: {
        en: "* We cache Gmail responses fully encrypted for a couple of minutes in order to avoid hitting Gmail API limits. (Typically 1-2 minutes)",
        tr: "* Gmail yanıtlarını tamamen şifreli bir şekilde birkaç dakika boyunca önbelleğe alıyoruz, böylece Gmail API sınırlarını aşmaktan kaçınıyoruz."
    },
    newMailIntegrationModalAddGmailLabel: {
        en: "Add Gmail Feed",
        tr: "Gmail Akışı Ekle"
    },
    sideMenuFeedsTitle: {
        en: "Your Feeds",
        tr: "Akışların"
    },
    sideMenuFeedMembers: {
        en: "Feed members",
        tr: "Akış üyeleri"
    },
    sideMenuFeedSettings: {
        en: "Feed settings",
        tr: "Akış ayarları"
    },
    feedPageTitle: {
        en: "Feed",
        tr: "Akış"
    },
    feedPageEmptyLabel: {
        en: "There isn't any content in this feed",
        tr: "Bu akışta herhangi bir öge bulunmuyor"
    },
    feedPageLoadMoreLabel: {
        en: "Load More",
        tr: "Daha Fazla"
    },
    feedItemLabelToday: {
        en: "Today",
        tr: "Bugün"
    },
    feedItemLabelYesterday: {
        en: "Yesterday",
        tr: "Dün"
    },
    feedLastUpdateLabel: {
        en: "Last update ${date}",
        tr: "Son güncelleme ${date}"
    },
    feedItemDetailCreateTask: {
        en: "Create A Task",
        tr: "Görev Oluştur"
    },
    feedItemDetailOpenInProvider_GOOGLE: {
        en: "Open in Gmail",
        tr: "Gmail de Görüntüle"
    },
    newTaskFormFeedItemDefaultTitle: {
        en: "Feed item added",
        tr: "Akış elemanı eklendi"
    },
    taskDetailFeedsTitle: {
        en: "Related Feed Items",
        tr: "İlgili Akış Elemanları"
    },
    deleteFeedCardTitle: {
        en: "Delete Feed",
        tr: "Akışı Sil"
    },
    deleteFeedCardText: {
        en: "Deleting feed does not deletes task related to them but removes relation.",
        tr: "Akışı silmek bu akışla bağlantılı görevleri silmez yanlızca aralarındaki bağı kopartır."
    },
    deleteFeedButton: {
        en: "Delete Feed",
        tr: "Akışı Sil"
    },
    deleteFeedCardAreYouSureTitle: {
        en: "Are you sure to delete this feed?",
        tr: "Bu akışı silmek istediğinize emin misiniz?"
    },
    deleteFeedCardAreYouSureText: {
        en: "This action can not be undone but you can always re-add feed.",
        tr: "Bu işlem geri alınamaz ancak her zaman tekrar akış ekleyebilirsiniz."
    },
    feedMemberListTitle: {
        en: "Feed Members",
        tr: "Akış Üyeleri"
    },
    feedMemberListText: {
        en: "Only members below and workspace admins can see feed content.",
        tr: "Yanlızca aşağıdaki akış üyeleri ve çalışma alanı yöneticileri akış içeriğine erişebilir."
    },
    feedMemberListItemOwner: {
        en: "Owner",
        tr: "Oluşturan"
    },
    feedMemberListItemUser: {
        en: "Member",
        tr: "Üye"
    },
    feedMemberListEmptyLabel: {
        en: "No feed member found.",
        tr: "Hiçbir üye bulunamadı."
    },
    deleteFeedMemberAreYouSureTitle: {
        en: "Kick Member",
        tr: "Üyeyi Akış Üyelerinden At"
    },
    deleteFeedMemberAreYouSureText: {
        en: "Are you sure to remove member access from this feed?",
        tr: "Üyeyi akış üyelerinden atmak istediğinize emin misiniz?"
    },
    deleteFeedMemberAreYouSureConfirmLabel: {
        en: "Kick",
        tr: "At"
    },
    feedMemberAddMember: {
        en: "Add Member",
        tr: "Üye Ekle"
    },
    workspaceMemberPickerModalTitle: {
        en: "Workspace Members",
        tr: "Çalışma Alanı Üyeleri"
    },
    workspaceMemberPickerModalFilterPlaceholder: {
        en: "Filter by username",
        tr: "Kullanıcı adına göre filtrele"
    },
    workspaceMemberPickerModalEmptyState: {
        en: "No workspace member found",
        tr: "Hiçbir çalışma alanı üyesi bulunamadı"
    },
    workspaceMemberPickerModalCancelButton: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    workspaceMemberPickerModalDeselectButton: {
        en: "Deselect",
        tr: "Seçimi Kaldır"
    },
    workspaceMemberPickerModalSelectButton: {
        en: "Select",
        tr: "Seç"
    },
    calendarDayViewNothingPlannedLabel: {
        en: "Nothing planned for ${weekday}",
        tr: "${weekday} için planlanmış bir şey yok"
    },
    calendarWeekAgendaNothingPlannedLabel: {
        en: "Nothing planned",
        tr: "Planlanmış bir şey yok"
    },
    calendarWeekAgendaPreviousWeekButton: {
        en: "Previous Week",
        tr: "Önceki Hafta"
    },
    calendarWeekAgendaNextWeekButton: {
        en: "Next Week",
        tr: "Sonraki Hafta"
    },
    calendarDayViewEventCountLabel: {
        en: "${count} events",
        tr: "${count} etkinlik"
    },
    calendarDayViewSingleEventCountLabel: {
        en: "1 event",
        tr: "1 etkinlik"
    },
    calendarDayViewScheduledSectionLabel: {
        en: "Scheduled",
        tr: "Saatli"
    },
    calendarDayViewNewTaskButton: {
        en: "New Task",
        tr: "Yeni Görev"
    },
    taskDetailCommentsNewComment: {
        en: "New Comment",
        tr: "Yeni Yorum"
    },
    taskNumbersOverviewTtitle: {
        en: "Overview",
        tr: "Genel Bakış"
    },
    taskNumbersOverviewTotalOpenTaskCount: {
        en: "Open",
        tr: "Açık"
    },
    taskNumbersOverviewTotalClosedTaskCount: {
        en: "Closed",
        tr: "Kapatılmış"
    },
    taskNumbersOverviewTotalTaskCount: {
        en: "Total",
        tr: "Toplam"
    },
    taskNumbersDeadlineComingUpCount: {
        en: "Deadline Coming Up",
        tr: "Son Tarihi Yaklaşanlar"
    },
    taskNumbersMissedDeadlineCount: {
        en: "Missed Deadline",
        tr: "Son Tarihi Geçen"
    },
    workflowStateGroupStats_BACKLOG: {
        en: "Backlog",
        tr: "Geri Plan"
    },
    workflowStateGroupStats_NOT_STARTED: {
        en: "Not Started",
        tr: "Henüz Başlamamış"
    },
    workflowStateGroupStats_STARTED: {
        en: "Started",
        tr: "Başlamış"
    },
    workflowStateGroupStats_COMPLETED: {
        en: "Completed",
        tr: "Tamamlanan"
    },
    workflowStateGroupStats_CANCELLED: {
        en: "Cancelled",
        tr: "Vazgeçildi"
    },
    workflowStateGroupStatsTitle: {
        en: "Workflow State Groups",
        tr: "İş Akışı Durumlarına Göre"
    },
    teamLongLastingTasksTitle: {
        en: "Oldest Waiting Tasks",
        tr: "Uzun Süredir Sonuçlanmamış Görevler"
    },
    teamLastActivitiesTitle: {
        en: "Last Activities",
        tr: "Son Aktiviteler"
    },
    teamHomePageTitle: {
        en: "Team ${teamName} Home",
        tr: "Genel Bakış - ${teamName}"
    },
    sideMenuTeamCalendarsTitle: {
        en: "Team Calendars",
        tr: "Ekip Takvimleri"
    },
    sideMenuExternalCalendarsTitle: {
        en: "External Calendars",
        tr: "Harici Takvimler"
    },
    sideMenuAddCalendarIntegrationLabel: {
        en: "Add Calendar",
        tr: "Takvim Ekle"
    },
    newCalendarIntegrationModalLabel: {
        en: "We carefully minimized the scope of access. All requested permissions are necessary for us to list your calendars. Your calendars and their events are not recorded by Jinear, and they are not used for any data processing purposes.",
        tr: "Erişim kapsamını dikkatlice en aza indirdik. İstenen tüm izinler, takvimlerinizi listelememiz için gereklidir. Takvimleriniz ve etkinlikleriniz Jinear tarafından kayit altina alınmaz, hiçbir veri işleme için kullanılmazlar."
    },
    newCalendarIntegrationModalLabelSubtext: {
        en: "* We cache Google Calendar responses fully encrypted for a couple of minutes in order to avoid hitting Google Calendar API limits. (Typically 1-2 minutes)",
        tr: "* Google Takvim yanıtlarını tamamen şifreli bir şekilde birkaç dakika boyunca önbelleğe alıyoruz, böylece Google Calendar API sınırlarını aşmaktan kaçınıyoruz."
    },
    newCalendarIntegrationModalAddGoogleCalendarLabel: {
        en: "Add Google Calendar",
        tr: "Google Takvim Ekle"
    },
    newCalendarIntegrationModalTitle: {
        en: "New Calendar Integration",
        tr: "Yeni Takvim Entegrasyonu"
    },
    unnamedCalendar: {
        en: "Unnamed Calendar",
        tr: "Adlandırılmamış Takvim"
    },
    sideMenuCalendarMembers: {
        en: "Calendar members",
        tr: "Takvim üyeleri"
    },
    sideMenuCalendarSettings: {
        en: "Calendar settings",
        tr: "Takvim ayarları"
    },
    calendarEventDetailDescription: {
        en: "No description",
        tr: "Açıklama girilmedi"
    },
    calendarEventDetailDescriptionEdit: {
        en: "Edit",
        tr: "Düzenle"
    },
    calendarEventDetailDescriptionSave: {
        en: "Save",
        tr: "Kaydet"
    },
    calendarEventDetailDescriptionCancel: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    calendarEventTitleChangeModalTitle: {
        en: "Update Title",
        tr: "Başlığı Güncelle"
    },
    calendarEventTitleChangeModalInfoText: {
        en: "Please provide an another title for calendar event.",
        tr: "Takvim etkinliği için yeni bir başlık girin."
    },
    calendarEventModalGoToSourceLink: {
        en: "Open External Link",
        tr: "Kaynağında Görüntüle"
    },
    calendarEventModalDeleteEvent: {
        en: "Delete",
        tr: "Sil"
    },
    calendarEventCalendarExternalSourceChange: {
        en: "Change Calendar",
        tr: "Takvimi Değiştir"
    },
    genericDateButtonLabel: {
        en: "Pick A Date",
        tr: "Bir Tarih Seçin"
    },
    calendarEventAllDayButtonLabel: {
        en: "All Day",
        tr: "Tüm Gün"
    },
    calendarEventSpesificDatesButtonLabel: {
        en: "Spesific Dates",
        tr: "Spesifik Tarih"
    },
    calendarEventDateStart: {
        en: "Start",
        tr: "Başlangıç"
    },
    calendarEventDateEnds: {
        en: "End",
        tr: "Bitiş"
    },
    calendarDescriptionSaving: {
        en: "Saving",
        tr: "Kayıt ediliyor"
    },
    calendarTitleSaving: {
        en: "Saving",
        tr: "Kayıt ediliyor"
    },
    calendarTitleNotProvided: {
        en: "(No Title)",
        tr: "(Başlıksız)"
    },
    calendarDatesSaveButton: {
        en: "Save",
        tr: "Kaydet"
    },
    calendarDatesCancelButton: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    calendarDatesSaving: {
        en: "Saving",
        tr: "Kayıt ediliyor"
    },
    calendarSourceButtonHide: {
        en: "Hide",
        tr: "Gizle"
    },
    calendarMemberListTitle: {
        en: "Calendar Members",
        tr: "Takvim Üyeleri"
    },
    calendarMemberListText: {
        en: "Only members below and workspace admins can see calendar content.",
        tr: "Yanlızca aşağıdaki takvim üyeleri ve çalışma alanı yöneticileri takvim içeriğine erişebilir."
    },
    calendarMemberAddMember: {
        en: "Add Member",
        tr: "Üye Ekle"
    },
    calendarMemberListEmptyLabel: {
        en: "No calendar member found.",
        tr: "Hiçbir üye bulunamadı."
    },
    calendarFilterByPropertyLabel: {
        en: "Filter with",
        tr: "Şununla filtrele"
    },
    calendarFilterByBoardButton: {
        en: "Related Board(s)",
        tr: "İlgili Pano"
    },
    calendarFilterByAssigneeButton: {
        en: "Assignee(s)",
        tr: "Atanan"
    },
    calendarFilterByCollaboratorButton: {
        en: "Collaborator(s)",
        tr: "Ortak çalışan"
    },
    calendarFilterByWorkflowStatusButton: {
        en: "Workflow Status(es)",
        tr: "İş akışı durumu"
    },
    workspaceWideWorkflowStatusPickerModalTitle: {
        en: "Pick workflow statuses",
        tr: "İş akışı durumu seç"
    },
    workspaceWideWorkflowStatusPickerModalEmptyState: {
        en: "No teams found",
        tr: "Takım bulunamadı"
    },
    workspaceWideWorkflowStatusPickerModalSelectButton: {
        en: "Select",
        tr: "Seç"
    },
    workspaceWideWorkflowStatusPickerModalCancelButton: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    deleteCalendarMemberAreYouSureTitle: {
        en: "Kick Member",
        tr: "Üyeyi Takvim Üyelerinden At"
    },
    deleteCalendarMemberAreYouSureText: {
        en: "Are you sure to remove member access from this calendar?",
        tr: "Üyeyi takvim üyelerinden atmak istediğinize emin misiniz?"
    },
    deleteCalendarMemberAreYouSureConfirmLabel: {
        en: "Kick",
        tr: "At"
    },
    calendarMemberListItemOwner: {
        en: "Owner",
        tr: "Oluşturan"
    },
    calendarMemberListItemUser: {
        en: "Member",
        tr: "Üye"
    },
    activeCalendarMemberKick: {
        en: "Kick Member",
        tr: "Üyeyi At"
    },
    deleteCalendarCardAreYouSureTitle: {
        en: "Are you sure to delete this calendar?",
        tr: "Bu takvimi silmek istediğinize emin misiniz?"
    },
    deleteCalendarCardAreYouSureText: {
        en: "This action can not be undone but you can always re-add calendar.",
        tr: "Bu işlem geri alınamaz ancak her zaman tekrar takvim ekleyebilirsiniz."
    },
    deleteCalendarButton: {
        en: "Delete Calendar",
        tr: "Takvimi Sil"
    },
    deleteCalendarCardTitle: {
        en: "Delete Calendar",
        tr: "Takvimi Sil"
    },
    deleteCalendarCardText: {
        en: "Deleting the calendar does not delete the calendar from the original source and the events associated with this calendar, it only disconnects it from Jinear.",
        tr: "Takvimi silmek orijinal kaynaktaki takvimi ve bu takvim ile bağlantılı etkinlikleri silmez yanlızca Jinear ile bağı kopartır."
    },
    homePageFeatureTitle_Calendar: {
        en: "First class calendar experience to manage your tasks not just a Google Calendar skin",
        tr: "Görevlerinizi takip etmek için kaliteli bir takvim deneyimi"
    },
    homePageFeatureText_Calendar: {
        en: "Manage your or your teams tasks in calendar. You can always integrate Google Calendar and grant access to your teammates.",
        tr: "Sizin veya takımınızın görevlerini takvim üzerinden takip edin. Ayrıca Google Takvim deki takvimlerinizi bağlayıp isterseniz takım arkadaslarınıza da erisim yetkisi verebilirsiniz."
    },
    homePageFeatureTitle_GoogleCalendar: {
        en: "Google Calendar Support",
        tr: "Google Takvim Desteği"
    },
    homePageFeatureText_GoogleCalendar: {
        en: "Manage your Google Calendar events from Jinear. You can also share calendars with your workspace members.",
        tr: "Google Takvim etkinliklerinizi Jinear üzerinden takip edin. Ayrıca çalışma alanındaki arkadaşlarınıza da erisim yetkisi verebilirsiniz."
    },
    homePageFeatureTitle_Share: {
        en: "Subscribe From Other Calendars",
        tr: "Diğer Takvimlerden Görevlerinizi Takip Edin"
    },
    homePageFeatureText_Share: {
        en: "You can create a shareable link for your Jinear workspace and track your tasks in your other calendar apps.",
        tr: "Jinear çalışma alanınız için paylaşılabilir bir bağlantı oluşturabilir ve görevlerinizi diğer takvim uygulamalarınızda takip edebilirsiniz."
    },
    homePageFeatureTitle_Reminder: {
        en: "Create Reminders",
        tr: "Anımsatıcılar Oluşturun"
    },
    homePageFeatureText_Reminder: {
        en: "You can set reminders for your tasks.",
        tr: "Görevleriniz için anımsatıcılar oluşturabilirsiniz."
    },
    homePageFeatureTitle_FilesAndComments: {
        en: "Attach Files & Make Comments",
        tr: "Dosya ve Yorum Ekleyin"
    },
    homePageFeatureText_FilesAndComments: {
        en: "Add relevant files and leave comments on your tasks.",
        tr: "İlgili dosyaları ekleyin ve görevleriniz hakkında yorum yapın."
    },
    homePageFeatureTitle_ListAndFilterYourTasks: {
        en: "List & Manage",
        tr: "Listele ve Yönet"
    },
    homePageFeatureText_ListAndFilterYourTasks: {
        en: "Display your tasks in either list view or column view. Update their statuses.",
        tr: "Görevlerinizi liste görünümü veya sütun görünümü olarak görüntüleyin. Durumlarını güncelleyin."
    },
    homePageFeatureTitle_NewTeam: {
        en: "Create Teams",
        tr: "Ekipler Oluşturun"
    },
    homePageFeatureText_NewTeam: {
        en: "Create teams, add different people to them and manage your task.",
        tr: "Takımlar oluşturun, farklı kişileri ekleyin ve görevlerinizi yönetin."
    },
    homePageFeatureTitle_NewProject: {
        en: "Initialize Projects",
        tr: "Projeler Oluşturun"
    },
    homePageFeatureText_NewProject: {
        en: "Create projects that you can track with multiple teams and set milestones.",
        tr: "Birden çok ekip ile takip edebileceğiniz projeler oluşturun ve hedef noktaları belirleyin."
    },
    homePageFeatureTitle_NewProjectFeedPost: {
        en: "Update your clients",
        tr: "Müşterilerinize güncellemeler verin"
    },
    homePageFeatureText_NewProjectFeedPost: {
        en: "Create posts about your project updates that your clients can follow on projects feed.",
        tr: "Proje güncellemeri hakkında gönderiler oluşturun. Müşterileriniz proje akışından güncellemeri takip etsin."
    },
    homePageFeatureTitle_Task: {
        en: "Powerful task management",
        tr: "Zengin görev yönetimi"
    },
    homePageFeatureText_Task: {
        en: "Create tasks and assign team mates, set planned or due dates, comment, attach files, add reminders, link other tasks.",
        tr: "Yarattığınız görevleri takım arkadaşlarınıza atayın, yapılacak tarihi veya son tarihi girin, yorumlar ekleyin, dosya iliştirin, anımsatıcılar oluşturun, diğer görevler ile ilişkilendirin."
    },
    homePageFeatureTitle_Feed_GMail: {
        en: "Integrate Gmail And Create Feeds & Tasks",
        tr: "Gmail'i entegre edin, Akış ve Görevler oluşturun"
    },
    homePageFeatureText_Feed_Mail: {
        en: "Useful for initializing 8tasks directly from inbox. You can add your company’s mail like support@yourcompany.com to feed and add team mates to it so they can view incoming requests and take action. Or add your personal mail for personal use and create tasks.",
        tr: "Gelen kutusundan doğrudan görevler başlatmak için kullanışlıdır. destek@şirketiniz.com gibi şirketinizin posta adresininden bir akış oluşturabilir ve ekibinizi ekleyebilirsiniz, böylece ilgili ekip üyeleri gelen talepleri görebilir ve harekete geçebilirler. Veya kişisel kullanım için kişisel postanızı ekleyin ve görevler oluşturun"
    },
    calendarEventsShareableKeyModalTitle: {
        en: "Public Address in iCal Format",
        tr: "iCal Biçimindeki Herkese Açık Adres"
    },
    calendarEventsShareableKeyModalText: {
        en: "Use this address to access the calendar of events in this workspace from other applications.",
        tr: "Bu çalışma alanındaki etkinlikler takvimine başka uygulamalardan erişmek için bu adresi kullanın."
    },
    calendarEventsShareableKeyModalSubText: {
        en: "This adress generated only for you. Anyone with this link can list your events so do not share it with anyone. You can re-generate if you share link accidentally.",
        tr: "Bu adres yalnızca sizin için oluşturuldu. Bu bağlantıya sahip herkes etkinliklerinizi listeleyebilir, bu yüzden kimseyle paylaşmayın. Bağlantıyı yanlışlıkla paylaşırsanız yeniden oluşturabilirsiniz."
    },
    calendarEventsShareableKeyModalCopy: {
        en: "Copy Link",
        tr: "Linki Kopyala"
    },
    accountDeleteButtonTitle: {
        en: "Delete Your Account",
        tr: "Hesabınızı Silin"
    },
    accountDeleteButtonLabel: {
        en: "Delete Account",
        tr: "Hesabı Sil"
    },
    accountDeleteAreYouSureTitle: {
        en: "Are you sure to delete account?",
        tr: "Hesabı silmek istediğine emin misin?"
    },
    accountDeleteAreYouSureText: {
        en: "We will send you a confirmation email. If you choose to follow the link provided in the email, your account and personal information will be deleted. This action can not be undone.",
        tr: "Sana bir onay e-postası göndereceğiz. E-postada verdiğimiz bağlantıyı takip ederseniz, hesabınız ve kişisel bilgileriniz silinecektir. Bu işlem geri alınamaz."
    },
    accountDeleteAreYouSureTextWithoutEmailConfirm: {
        en: "Your account and personal information will be deleted. This action can not be undone.",
        tr: "Hesabınız ve kişisel bilgileriniz silinecektir. Bu işlem geri alınamaz."
    },
    accountDeleteAreYouSureConfirmLabel: {
        en: "Confirm",
        tr: "Onaylıyorum"
    },
    accountDeleteConfirmPageSuccessTitle: {
        en: "Your account has been deleted successfully",
        tr: "Hesabın başarıyla silindi"
    },
    accountDeleteConfirmPageFailureTitle: {
        en: "Account deletion has failed",
        tr: "Hesap silme başarısız"
    },
    accountDeleteConfirmPageFailureText: {
        en: "Your request might be timed out. Please try again later or contact us.",
        tr: "İsteğiniz zaman aşımına uğramış olabilir. Lütfen daha sonra tekrar deneyin veya bizimle irtibata geçin."
    },
    accountDeletionMailSendSuccessfully: {
        en: "Account deletion email successfully sent.",
        tr: "Hesap silme e-postası başarıyla gönderildi."
    },
    accountDeletedSuccessfully: {
        en: "Account successfully deleted.",
        tr: "Hesap başarıyla silindi."
    },
    calendarSyncing: {
        en: "Syncing",
        tr: "Eşitleniyor"
    },
    sideMenuChannelsTitle: {
        en: "Channels",
        tr: "Kanallar"
    },
    channelHeaderMembersMore: {
        en: "...${number} more",
        tr: "...${number} daha"
    },
    channelSettingsModalMembersTab: {
        en: "Members",
        tr: "Üyeler"
    },
    channelMemberRole_OWNER: {
        en: "Owner",
        tr: "Kanal Sahibi"
    },
    channelMemberRole_ADMIN: {
        en: "Admin",
        tr: "Yönetici"
    },
    channelMemberRole_MEMBER: {
        en: "Member",
        tr: "Üye"
    },
    channelMemberRole_ROBOT: {
        en: "Robot",
        tr: "Robot"
    },
    deleteChannelMemberAreYouSureTitle: {
        en: "Kick Member",
        tr: "Üyeyi Kanaldan At"
    },
    deleteChannelMemberAreYouSureText: {
        en: "Are you sure to kick member from this channel?",
        tr: "Üyeyi bu kanaldan atmak istediğinize emin misiniz?"
    },
    deleteChannelMemberAreYouSureConfirmLabel: {
        en: "Kick",
        tr: "At"
    },
    addMemberToChannel: {
        en: "Add Member",
        tr: "Üye Ekle"
    },
    leaveChannel: {
        en: "Leave Channel",
        tr: "Kanaldan Ayrıl"
    },
    channelGeneralInfoChannelTitle: {
        en: "Channel Title",
        tr: "Kanal Başlığı"
    },
    channelSettingsModalInfoTab: {
        en: "Info",
        tr: "Genel"
    },
    channelTitleChangeModalTitle: {
        en: "Update Title",
        tr: "Başlığı Güncelle"
    },
    channelTitleChangeModalInfoText: {
        en: "Please provide an another title for channel.",
        tr: "Kanal için yeni bir başlık girin."
    },
    channelGeneralInfoChanelVisibility: {
        en: "Channel Visibility",
        tr: "Kanal Görünülürlüğü"
    },
    channelGeneralInfoChanelVisibility_EVERYONE: {
        en: "Everyone",
        tr: "Herkes"
    },
    channelGeneralInfoChanelVisibility_MEMBERS_ONLY: {
        en: "Channel Members",
        tr: "Kanal Üyeleri"
    },
    channelGeneralInfoChanelVisibility_PUBLIC_WITH_GUESTS: {
        en: "Public with guests",
        tr: "Ziyaretçiler Dahil Herkese"
    },
    channelGeneralInfoChanelVisibility_description_EVERYONE: {
        en: "Everyone in workspace can list and join this channel.",
        tr: "Çalışma alanı içerisindeki herkes"
    },
    channelGeneralInfoChanelVisibility_description_MEMBERS_ONLY: {
        en: "Only channel members can see this channel.",
        tr: "Yanlızca kanal üyeleri kanalı görebilir."
    },
    channelGeneralInfoChanelVisibility_description_PUBLIC_WITH_GUESTS: {
        en: "Channel is public everyone including guests can see this channel.",
        tr: "Kanal herkese açık, ziyaretçiler dahil kanal içeriği görüntülenebilir."
    },
    channelGeneralInfoChanelParticipation: {
        en: "Channel Participation",
        tr: "Mesaj Gönderimi"
    },
    channelGeneralInfoChanelParticipation_EVERYONE: {
        en: "Everyone in Channel",
        tr: "Kanaldaki Herkes"
    },
    channelGeneralInfoChanelParticipation_ADMINS_CAN_START_CONVERSATION_EVERYONE_CAN_REPLY: {
        en: "Limited Replies",
        tr: "Limitli Cevaplandırma"
    },
    channelGeneralInfoChanelParticipation_READ_ONLY: {
        en: "Ready Only",
        tr: "Salt Okunur"
    },
    channelGeneralInfoChanelParticipation_description_EVERYONE: {
        en: "Everyone in channel can start thread and reply.",
        tr: "Kanaldaki herkes sohbet başlatabilir ve cevaplayabilir. "
    },
    channelGeneralInfoChanelParticipation_description_ADMINS_CAN_START_CONVERSATION_EVERYONE_CAN_REPLY: {
        en: "Admins can start conversation, everyone on channel can reply.",
        tr: "Yöneticiler sohbet başlatabilir, kanaldaki herkes cevaplayabilir."
    },
    channelGeneralInfoChanelParticipation_description_READ_ONLY: {
        en: "Only admins can post and reply.",
        tr: "Yanlızca yöneticiler gönderi oluşturabilir."
    },
    newThreadInputPlaceholder: {
        en: "Start a new thread...",
        tr: "Yeni bir gönderi oluşturun..."
    },
    newThreadButtonLabel: {
        en: "Post",
        tr: "Gönder"
    },
    newThreadFloatingButtonLabel: {
        en: "New Thread",
        tr: "Yeni Gönderi"
    },
    threadReplyMessageInputButton: {
        en: "Reply",
        tr: "Cevapla"
    },
    threadReplyMessageInputPlaceholder: {
        en: "Reply with a message",
        tr: "Bir mesaj ile cevapla"
    },
    threadMessageRemainingMessageCount: {
        en: "...{count} more messages",
        tr: "...{count} mesaj daha"
    },
    threadMessageListLoadMore: {
        en: "Show older",
        tr: "Önceki mesajları görüntüle"
    },
    threadsLoadMore: {
        en: "Show older",
        tr: "Önceki gönderileri görüntüle"
    },
    threadsEmpty: {
        en: "There isn't any threads yet.",
        tr: "Herhangi bir gönderi bulunamadı."
    },
    threadsEmptyText: {
        en: "This channel is ready for discussion! Be the first to start a new thread to organize a conversation around a specific topic.",
        tr: "Bu kanal sohbete hazır! Belirli bir konu etrafında bir sohbet düzenlemek için ilk başlığı siz başlatın."
    },
    newChannelButton: {
        en: "Create Channel",
        tr: "Kanal Oluştur"
    },
    newChannelModalTitle: {
        en: "Create Channel",
        tr: "Kanal Oluştur"
    },
    newChannelModalFormChannelTitle: {
        en: "Channel Title",
        tr: "Kanal Başlığı"
    },
    newChannelModalFormSubmit: {
        en: "Create Channel",
        tr: "Kanalı Oluştur"
    },
    sideMenuConversations: {
        en: "Conversations",
        tr: "Sohbetler"
    },
    newConversationButton: {
        en: "New Conversation",
        tr: "Yeni Mesaj"
    },
    conversationsScreenTitle: {
        en: "Conversation Settings",
        tr: "Sohbet Ayarları"
    },
    conversationLoadMore: {
        en: "Show older",
        tr: "Önceki mesajları görüntüle"
    },
    conversationEmpty: {
        en: "There isn't any messages yet.",
        tr: "Herhangi bir mesaj bulunamadı."
    },
    joinChannelButton: {
        en: "Join Channel (${number})",
        tr: "Kanala Katıl (${number})"
    },
    channelListModalTitle: {
        en: "Channels",
        tr: "Kanallar"
    },
    channelListModalJoinChannel: {
        en: "Join",
        tr: "Katıl"
    },
    newConversationModalTitle: {
        en: "New Conversation",
        tr: "Yeni Sohbet"
    },
    workspaceMemberInputPickerModalEmptyState: {
        en: "No workspace member found",
        tr: "Hiçbir çalışma alanı üyesi bulunamadı"
    },
    newConversationSend: {
        en: "Send",
        tr: "Gönder"
    },
    newConversationSendToEmpty: {
        en: "Please select one or more member",
        tr: "Mesaj gönderilecek kişi seçin"
    },
    conversationPageEmptyStateSubTitle: {
        en: "No conversation selected.",
        tr: "Herhangi bir sohbet seçilmedi."
    },
    conversationPageEmptyStateText: {
        en: "Please select a conversation from the list or initiate a new one to begin your communication. Streamline your business interactions with seamless messaging.",
        tr: "Lütfen listeden bir konuşma seçin veya yeni bir konuşma başlatarak iletişime geçin."
    },
    selfHostWaitlistModalTitle: {
        en: "Let us inform you",
        tr: "Size haber verelim"
    },
    selfHostWaitlistModalInfoText: {
        en: "We're working on self hosting option. Please provide an email address and we let you know when it's ready.",
        tr: "Self-hosting seçeneği üzerinde çalışıyoruz. Hazır olduğunda size haber vermemiz için lütfen e-posta adresinizi girin."
    },
    newTaskEventType_TASK: {
        en: "Task",
        tr: "Görev"
    },
    newTaskEventType_EVENT: {
        en: "Event",
        tr: "Etkinlik"
    },
    externalCalendarAndSourcePickerNewEvent: {
        en: "New Event",
        tr: "Yeni Etkinlik"
    },
    newEventModalEventSummary: {
        en: "Title",
        tr: "Başlık"
    },
    newEventInsertSuccess: {
        en: "Event created",
        tr: "Etkinlik oluşturuldu"
    },
    newTaskModalCalendarEventCreate: {
        en: "Create Event",
        tr: "Etkinlik Oluştur"
    },
    newTaskModalCalendarEventCancel: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    newTaskModalAddCalendar: {
        en: "You can easily integrate your Google calendars into Jinear, allowing you to manage and organize all your events and appointments in one convenient place.",
        tr: "Google takvimlerinizi kolayca Jinear'a entegre edebilir, tüm etkinliklerinizi ve randevularınızı tek bir yerde yönetip düzenleyebilirsiniz."
    },
    deleteCalendarEventAreYouSureTitle: {
        en: "Delete Event",
        tr: "Etkinliği Sil"
    },
    deleteCalendarEventAreYouSureText: {
        en: "Are you sure to delete event? This action can not be undone!",
        tr: "Etkinliği silmek istediğinizden emin misiniz? Bu işlem geri alınamaz!"
    },
    deleteCalendarEventAreYouSureConfirmLabel: {
        en: "Delete",
        tr: "Sil"
    },
    headerInstallPwaButtonLabel: {
        en: "Install",
        tr: "Yükle"
    },
    headerInstallPwaButtonTooltip: {
        en: "Learn how to install Jinear on your device",
        tr: "Cihazınıza Jinear'ı nasıl yükleyeceğinizi görün"
    },
    installPwaInstructionsModalTitle: {
        en: "Install Application",
        tr: "Uygulamayı Yükle"
    },
    installPwaInstructionsAsPWAButton: {
        en: "Install Application As PWA",
        tr: "Uygulamayı Web App Olarak Yükle"
    },
    installFromAppStores: {
        en: "Install Jinear on your device from applications store below",
        tr: "Jinear'ı cihazınıza uygulama mağazaları aracılığı ile yükleyin"
    },
    installPwaInstructionsModalIOSTitle: {
        en: "Install Jinear on your iOS Device as a Web App",
        tr: "Jinear'ı iOS cihazınıza web uygulaması şeklinde yüklemek için"
    },
    installPwaInstructionsModalIOS_step1: {
        en: "Visit the <a href='https://jinear.co' target='_blank' rel='noopener noreferrer'>jinear.co</a> on Safari.",
        tr: "Safari kullanarak <a href='https://jinear.co' target='_blank' rel='noopener noreferrer'>jinear.co</a> adresine gidin."
    },
    installPwaInstructionsModalIOS_step2: {
        en: "Tap the 'Share' button.",
        tr: "Paylaş butonuna basın."
    },
    installPwaInstructionsModalIOS_step3: {
        en: "Select 'Add to Home Screen' from the popup.",
        tr: "'Ana Ekrana Ekle' seçeneğini seçin."
    },
    installPwaInstructionsModalIOS_step4: {
        en: "Tap 'Add' in the top right corner.",
        tr: "Sağ üst köşedeki 'Ekle' butonuna basın."
    },
    installPwaInstructionsModalAndroidTitle: {
        en: "Install Jinear on your Android Device as a Web App",
        tr: "Jinear'ı Android cihazınıza web uygulaması şeklinde yüklemek için"
    },
    installPwaInstructionsModalAndroid_step1: {
        en: "Visit the <a href='https://jinear.co' target='_blank' rel='noopener noreferrer'>jinear.co</a> on Chrome.",
        tr: "Chrome kullanarak <a href='https://jinear.co' target='_blank' rel='noopener noreferrer'>jinear.co</a> adresine gidin."
    },
    installPwaInstructionsModalAndroid_step2: {
        en: "On the right of the address bar, tap More (Three dots icon)",
        tr: "Adres çubuğunun yanında, 'Daha Fazla' ya basın. (Üç noktalı ikon)"
    },
    installPwaInstructionsModalAndroid_step3: {
        en: "Select 'Install App' from the popup.",
        tr: "'Uygulamayı Yükle' seçeneğini seçin."
    },
    sideMenuProjectsTitle: {
        en: "Projects",
        tr: "Projeler"
    },
    sideMenuTeamsTitle: {
        en: "Teams",
        tr: "Takımlar"
    },
    sideMenuYourWorkspaceTitle: {
        en: "Your Workspace Tasks",
        tr: "Çalışma Alanı Görevleri"
    },
    workspaceTeamListTitle: {
        en: "Teams",
        tr: "Ekipler"
    },
    workspaceTeamListEmpty: {
        en: "It seems there is no teams in this workspace.",
        tr: "Çalışma alanında hiçbir ekip bulunmuyor."
    },
    workspaceTeamListNewTeamButton: {
        en: "New Team",
        tr: "Yeni Ekip"
    },
    workspaceTeamsListItemJoinButton: {
        en: "Join",
        tr: "Katıl"
    },
    workspaceTeamsListItemLeaveButton: {
        en: "Leave",
        tr: "Ayrıl"
    },
    projectsAssignedListEmptyLabel: {
        en: "There isn't any projects you're related with.",
        tr: "Dahil olduğunuz herhangi bir proje bulunamadı."
    },
    projectsAssignedTitle: {
        en: "Assigned Projects",
        tr: "Dahil Olduğunuz Projeler"
    },
    projectsAllListEmptyLabel: {
        en: "There isn't any projects in this workspace.",
        tr: "Çalışma alanı altında herhangi bir proje bulunamadı."
    },
    projectsAllTitle: {
        en: "Projects",
        tr: "Projeler"
    },
    projectsArchivedTitle: {
        en: "Archived Projects (${num})",
        tr: "Arşivlenmiş Projeler (${num})"
    },
    projectsNewProjectButtonLabel: {
        en: "New Project",
        tr: "Yeni Proje"
    },
    genericPickerModalSelectButton: {
        en: "Select",
        tr: "Seç"
    },
    genericPickerModalCancelButton: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    genericPickerModalListEmptyLabel: {
        en: "There's nothing to select",
        tr: "Seçilebilecek bir şey bulunamadı"
    },
    newProjectModalTitle: {
        en: "New Project",
        tr: "Yeni Proje"
    },
    newProjectTitlePlaceholder: {
        en: "Project title",
        tr: "Proje başlığı"
    },
    newProjectFormSelectAtLeastATeam: {
        en: "Please assign project to a team",
        tr: "Projeyi en az bir takıma atayın"
    },
    newMilestoneTitlePlaceholder: {
        en: "Milestone title",
        tr: "Hedef noktası başlığı"
    },
    teamPickerButtonLabel: {
        en: "Select Team",
        tr: "Takım Seç"
    },
    teamPickerButtonMultiplePickedLabel: {
        en: "${number} teams selected",
        tr: "${number} takım seçildi"
    },
    teamPickerModalV2Title: {
        en: "Pick Team",
        tr: "Takım Seç"
    },
    teamPickerModalV2SearchBarPlaceholder: {
        en: "Search a team",
        tr: "Bir takım ara"
    },
    teamPickerModalV2NoTeamFound: {
        en: "No team found",
        tr: "Hiç bir takım bulunamadı"
    },
    newProjectFormRelatedTeamPickerButtonLabel: {
        en: "Related Teams",
        tr: "İlgili Ekipler"
    },
    newTaskFormLeadWorkspaceMemberPickerButtonLabel: {
        en: "Project Lead",
        tr: "Proje Lideri"
    },
    workspaceMemberPickerButtonLabel: {
        en: "Select Workspace Member",
        tr: "Çalışma Alanı Üyesi Seç"
    },
    workspaceMemberPickerButtonMultiplePickedLabel: {
        en: "${number} members selected",
        tr: "${number} üye seçildi"
    },
    datePickerButtonLabel: {
        en: "Pick Date",
        tr: "Tarih Seç"
    },
    newProjectFormStartDate: {
        en: "Start Date",
        tr: "Başlangıç Tarihi"
    },
    newProjectFormTargetDate: {
        en: "Target Date",
        tr: "Hedef Tarih"
    },
    projectPrioritySelectModalTitle: {
        en: "Pick Priority",
        tr: "Öncelik Seç"
    },
    projectPriority_NONE: {
        en: "No Priority",
        tr: "Öncelik Yok"
    },
    projectPriority_URGENT: {
        en: "Urgent",
        tr: "Acil"
    },
    projectPriority_HIGH: {
        en: "High",
        tr: "Yüksek"
    },
    projectPriority_MEDIUM: {
        en: "Medium",
        tr: "Orta"
    },
    projectPriority_LOW: {
        en: "Low",
        tr: "Düşük"
    },
    projectPriorityPickerButtonLabel: {
        en: "Priority",
        tr: "Öncelik"
    },
    projectStateSelectModalTitle: {
        en: "Pick State",
        tr: "Durum Seç"
    },
    projectState_BACKLOG: {
        en: "Backlog",
        tr: "Geri Plan"
    },
    projectState_PLANNED: {
        en: "Planned",
        tr: "Planlanmış"
    },
    projectState_IN_PROGRESS: {
        en: "In Progress",
        tr: "Devam Ediyor"
    },
    projectState_COMPLETED: {
        en: "Completed",
        tr: "Tamamlandı"
    },
    projectState_CANCELLED: {
        en: "Cancelled",
        tr: "Vazgeçildi"
    },
    projectStatePickerButtonLabel: {
        en: "State",
        tr: "Durum"
    },
    newProjectFormToggleMilestoneSectionButton: {
        en: "Milestones",
        tr: "Hedef Noktaları"
    },
    newProjectFromMilestoneListItemTargetDateButtonLabel: {
        en: "Target Date",
        tr: "Hedef Tarihi"
    },
    milestoneListItemTitleCanNotBeEmpty: {
        en: "Please provide a title for this milestone",
        tr: "Hedef noktası başlığı girin"
    },
    newProjectFormMilestonesTitle: {
        en: "Milestones",
        tr: "Hedef Noktaları"
    },
    newProjectFormMilestonesNewButtonLabel: {
        en: "New Milestone",
        tr: "Hedef Noktası Ekle"
    },
    newProjectFormDescriptionPlaceholder: {
        en: "Write a description, a project brief, or collect ideas...",
        tr: "Bir açıklama yazın, bir proje özeti oluşturun veya fikirler toplayın..."
    },
    newProjectModalCancel: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    newProjectModalCreate: {
        en: "Create Project",
        tr: "Proje Oluştur"
    },
    datePickerModalUnpickButtonLabel: {
        en: "Unpick",
        tr: "Seçimi Kaldır"
    },
    projectRowTargetDate: {
        en: "Target Date",
        tr: "Hedef Tarihi"
    },
    projectRowStartDateDate: {
        en: "Start Date",
        tr: "Başlangıç Tarihi"
    },
    projectRowProjectLead: {
        en: "Project Lead ${leadUserName}",
        tr: "Proje Lideri ${leadUserName}"
    },
    projectRowProjectLeadPick: {
        en: "Project Lead",
        tr: "Proje Lideri"
    },
    teamsPageArchivedTeamsTitle: {
        en: "Archived",
        tr: "Arşivlenmiş"
    },
    projectTitleChangeModalTitle: {
        en: "Update Title",
        tr: "Başlığı Güncelle"
    },
    projectTitleChangeModalInfoText: {
        en: "Please provide an another title for project.",
        tr: "Proje için yeni bir başlık girin."
    },
    projectDetailPageTaskDescription: {
        en: "No description",
        tr: "Açıklama girilmedi"
    },
    projectDescriptionEdit: {
        en: "Edit",
        tr: "Düzenle"
    },
    projectDescriptionSave: {
        en: "Save",
        tr: "Kaydet"
    },
    projectDescriptionSaving: {
        en: "Saving",
        tr: "Kayıt ediliyor"
    },
    projectDescriptionCancel: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    projectDetailSetStartDate: {
        en: "Set Start Date",
        tr: "Başlangıç Tarihi Ata"
    },
    projectDetailSetTargetDate: {
        en: "Set Target Date",
        tr: "Hedef Tarih Ata"
    },
    projectDetailStartDate: {
        en: "Start Date",
        tr: "Başlangıç Tarihi"
    },
    projectDetailTargetDate: {
        en: "Target Date",
        tr: "Hedef Tarih"
    },
    projectDetailLead: {
        en: "Lead",
        tr: "Lider"
    },
    projectDetailRelatedTeams: {
        en: "Related Teams",
        tr: "İlgili Ekipler"
    },
    projectDetailMilestones: {
        en: "Milestones",
        tr: "Hedef Noktaları"
    },
    projectDetailMilestonesNewMilestone: {
        en: "New Milestone",
        tr: "Yeni Hedef Noktası"
    },
    projectAndMilestonePickerModalTitle: {
        en: "Pick Project & Milestone",
        tr: "Proje ve Hedef Noktası Seç"
    },
    projectAndMilestonePickerModalSelectProjectLabel: {
        en: "Select a project",
        tr: "Bir proje seç"
    },
    projectAndMilestonePickerModalSelectedProjectLabel: {
        en: "Selected project",
        tr: "Seçili proje"
    },
    projectAndMilestonePickerModalSelectMilestoneLabel: {
        en: "Select a milestone",
        tr: "Bir hedef noktası seç"
    },
    projectAndMilestonePickerModalSelectMilestoneSubTitleLabel: {
        en: "Each task must be assigned to a milestone.",
        tr: "Her görev bir hedef noktasına bağlı olmalıdır."
    },
    projectAndMilestonePickerModalSelectedMilestoneLabel: {
        en: "Selected milestone",
        tr: "Seçili hedef noktası"
    },
    projectAndMilestonePickerModalNoMilestoneText: {
        en: "There isn't any milestone found under this project.",
        tr: "Bu proje altında hiçbir hedef noktası bulunamadı."
    },
    projectAndMilestonePickerModalNoMilestoneButtonLabel: {
        en: "Create a Milestone",
        tr: "Hedef Noktası Oluştur"
    },
    projectAndMilestonePickerModalUnpickButtonLabel: {
        en: "Unpick",
        tr: "Seçimi Kaldır"
    },
    projectAndMilestonePickerModalNoProjectText: {
        en: "There isn't any project found under this workspace.",
        tr: "Bu çalışma alanı altında hiçbir proje bulunamadı."
    },
    projectAndMilestonePickerModalNoProjectButtonLabel: {
        en: "Create a Project",
        tr: "Proje Oluştur"
    },
    newMilestoneModalTitle: {
        en: "New Milestone",
        tr: "Yeni Hedef Noktası"
    },
    newMilestoneFormTitle: {
        en: "Milestone title",
        tr: "Hedef noktası başlığı"
    },
    newMilestoneFormProjectInfo: {
        en: "Create a milestone under following project",
        tr: "Aşağıda belirtilen proje altında bir hedef noktası oluşturun"
    },
    newMilestoneFormDescriptionPlaceholder: {
        en: "Write a description",
        tr: "Bir açıklama yazın"
    },
    newMilestoneFormTargetDateLabel: {
        en: "Select a target date for milestone",
        tr: "Hedef noktası için bir tarih girin"
    },
    newMilestoneFormTargetDate: {
        en: "Target Date",
        tr: "Hedef Tarihi"
    },
    newMilestoneModalCancel: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    newMilestoneModalCreate: {
        en: "Create Milestone",
        tr: "Hedef Noktası Oluştur"
    },
    projectDetailPageMilestoneDescription: {
        en: "No description",
        tr: "Açıklama girilmedi"
    },
    projectDetailPageMilestoneDescriptionEdit: {
        en: "Edit",
        tr: "Düzenle"
    },
    projectDetailPageMilestoneDescriptionSave: {
        en: "Save",
        tr: "Kaydet"
    },
    projectDetailPageDescriptionSaving: {
        en: "Saving",
        tr: "Kayıt ediliyor"
    },
    projectDetailPageMilestoneDescriptionCancel: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    milestoneTitleChangeModalTitle: {
        en: "Update Title",
        tr: "Başlığı Güncelle"
    },
    milestoneTitleChangeModalInfoText: {
        en: "Please provide an another title for milestone.",
        tr: "Hedef noktası için yeni bir başlık girin."
    },
    milestoneDescriptionSaving: {
        en: "Saving",
        tr: "Kayıt ediliyor"
    },
    milestoneDescriptionCancel: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    milestoneTasks: {
        en: "Milestone Tasks",
        tr: "Hedef Noktası Görevleri"
    },
    taskDetailPickProjectAndMilestoneButtonLabel: {
        en: "Assign To Project",
        tr: "Projeye Ata"
    },
    deleteMilestoneAreYouSureTitle: {
        en: "Delete Milestone",
        tr: "Hedef Noktasını Sil"
    },
    deleteMilestoneAreYouSureText: {
        en: "Are you sure to delete milestone <b>(${title})</b>? If you delete this milestone, associated task will no longer have a milestone. This action can not be undone!",
        tr: "Hedef noktasını <b>(${title})</b> silmek istediğinizden emin misiniz? Bu hedef noktasını silerseniz ilgili görevlerin bir hedef noktası olmayacaktır. Bu işlem geri alınamaz!"
    },
    deleteMilestoneAreYouSureConfirmLabel: {
        en: "Delete",
        tr: "Sil"
    },
    milestoneStateToggleButtonTooltip_IN_PROGRESS: {
        en: "Change milestone status to 'Completed'",
        tr: "Hedef noktasını 'Tamamlandı' olarak güncelle."
    },
    milestoneStateToggleButtonTooltip_COMPLETED: {
        en: "Change milestone status to 'In Progress'",
        tr: "Hedef noktasını 'Devam Ediyor' şeklinde güncelle."
    },
    projectDetailTabLabel: {
        en: "Project Detail",
        tr: "Proje Detayı"
    },
    projectFeedSettings: {
        en: "Feed Settings",
        tr: "Akış Ayarları"
    },
    projectUpdateAsArchived: {
        en: "Archive",
        tr: "Arşivle"
    },
    updateProjectAsArchivedTitle: {
        en: "Archive Project",
        tr: "Projeyi Arşivle"
    },
    updateProjectAsArchivedText: {
        en: "By archiving the project, you will prevent any changes from being made to it. Only workspace admins can list the project. Are you sure you want to archive the project?",
        tr: "Projeyi arşivleyerek üzerinde herhangi bir değişiklik yapılmasını engellersiniz. Yanlızca çalışma alanı yöneticileri projeyi listeleyebilir. Projeyi arşivlemek istediğinize emin misiniz?"
    },
    updateProjectAsArchivedConfirm: {
        en: "Archive",
        tr: "Arşivle"
    },
    projectArchivedIntoTitle: {
        en: "Project is archived",
        tr: "Proje Arşivlenmiş"
    },
    projectArchivedIntoText: {
        en: "This project has been archived and cannot be modified at the moment.",
        tr: "Bu proje arşivlenmiş ve şuanda bir değişiklik yapılamaz."
    },
    projectArchivedInfoUnarchive: {
        en: "Unarchive Project",
        tr: "Projeyi Tekrar Aktifleştir"
    },
    projectArchivedInfoUnarchiveDescription: {
        en: "You can continue to use this project as before by taking it out of the archive.",
        tr: "Bu projeyi arşivden çıkararak eskisi gibi kullanmaya devam edebilirsiniz."
    },
    projectFeedInfoSectionTitle: {
        en: "About Project",
        tr: "Proje Hakkında"
    },
    projectFeedInfoSectionText: {
        en: "You can add additional information about project to show all visitors of project feed.",
        tr: "Proje akışında tüm ziyaretçilere göstermek için proje hakkında ek bilgiler ekleyebilirsiniz."
    },
    projectFeedInfoPlaceholder: {
        en: "No info provided.",
        tr: "Açıklama girilmedi."
    },
    projectFeedInfoSave: {
        en: "Save",
        tr: "Kaydet"
    },
    projectFeedInfoSaving: {
        en: "Saving",
        tr: "Kayıt ediliyor"
    },
    projectFeedInfoCancel: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    projectFeedAccessType_PRIVATE: {
        en: "Private",
        tr: "Gizli"
    },
    projectFeedAccessType_PUBLIC: {
        en: "Public",
        tr: "Herkese Açık"
    },
    projectFeedAccessType_GUESTS_ONLY: {
        en: "Guests Only",
        tr: "Davetlilere Özel"
    },
    projectFeedAccessTypeSectionTitle: {
        en: "Feed Access",
        tr: "Akışa Erişim"
    },
    projectFeedAccessTypeSectionText: {
        en: "You can change who can see feed and posts.",
        tr: "Proje akışına kimin erişebileceğini ayarlayabilirsiniz."
    },
    projectFeedAccessType_PRIVATE_info: {
        en: "Feed only visible to workspace admins or team admins of project.",
        tr: "Akış yanlızca çalışma alanı yöneticileri veya proje takımlarının yöneticileri tarafından görüntülenebilir."
    },
    projectFeedAccessType_PUBLIC_info: {
        en: "Everyone with link can access feed.",
        tr: "Linke sahip herkes akışı görüntüleyebilir."
    },
    projectFeedAccessType_GUESTS_ONLY_info: {
        en: "Feed only accessible to guests.",
        tr: "Akış yanlızca davetliler tarafından görüntülenebilir."
    },
    projectPostInitializeAccessTypeSectionTitle: {
        en: "New Post Access",
        tr: "Yeni Gönderi Oluşturma"
    },
    projectPostInitializeAccessTypeSectionText: {
        en: "You can change who can create posts.",
        tr: "Proje akışında kimin gönderileri gönderebileceğini ayarlayabilirsiniz."
    },
    projectPostInitializeAccessType_WORKSPACE_ADMINS: {
        en: "Workspace Admins",
        tr: "Çalışma Alanı Yöneticileri"
    },
    projectPostInitializeAccessType_PROJECT_LEAD: {
        en: "Project Lead",
        tr: "Proje Lideri"
    },
    projectPostInitializeAccessType_PROJECT_TEAM_ADMINS: {
        en: "Project Team Admins",
        tr: "Proje Takım Yöneticileri"
    },
    projectPostInitializeAccessType_PROJECT_TEAM_MEMBERS: {
        en: "Project Team Members",
        tr: "Proje Takım Üyeleri"
    },
    projectPostInitializeAccessType_WORKSPACE_MEMBERS: {
        en: "Workspace Members",
        tr: "Çalışma Alanı Üyeleri"
    },
    projectPostInitializeAccessType_WORKSPACE_ADMINS_info: {
        en: "Only workspace admins can create feed posts.",
        tr: "Yanlızca çalışma alanı yöneticileri gönderi oluşturabilir."
    },
    projectPostInitializeAccessType_PROJECT_LEAD_info: {
        en: "Only project lead can create feed posts.",
        tr: "Yanlızca proje lideri göneri oluşturabilir."
    },
    projectPostInitializeAccessType_PROJECT_TEAM_ADMINS_info: {
        en: "Only project team admins can create feed posts",
        tr: "Yanlızca proje takım yöneticileri gönderi oluşturabilir."
    },
    projectPostInitializeAccessType_PROJECT_TEAM_MEMBERS_info: {
        en: "Only project team members can create feed posts.",
        tr: "Yanlızca proje proje takım üyeleri gönderi oluşturabilir."
    },
    projectPostInitializeAccessType_WORKSPACE_MEMBERS_info: {
        en: "Workspace Members can create feed posts.",
        tr: "Yanlızca proje çalışma alanı üyeleri gönderi oluşturabilir."
    },
    projectFeedUrlCopy: {
        en: "Copy Link",
        tr: "Linki Kopyala"
    },
    projectFeedUrlDelete: {
        en: "Delete",
        tr: "Sil"
    },
    projectFeedUrlGo: {
        en: "Go To Link",
        tr: "Linke Git"
    },
    projectFeedUrlTitle: {
        en: "Feed Link",
        tr: "Akış Linki"
    },
    projectFeedUrlText: {
        en: "You can add access project feed from here.",
        tr: "Proje akışında buradan ulaşabilirsiniz."
    },
    projectPostNewUpdatePlaceholder: {
        en: "Post an update about project",
        tr: "Proje hakkında bir güncelleme gönderin"
    },
    projectPostNewUpdateAddFile: {
        en: "Add attachment",
        tr: "Dosya ekle"
    },
    projectPostNewUpdatePost: {
        en: "Create a post",
        tr: "Gönderi oluştur"
    },
    projectPostGoBackToFeed: {
        en: "Back",
        tr: "Akışa Dön"
    },
    projectPostDeleteButton: {
        en: "Delete",
        tr: "Sil"
    },
    projectPostDeleteAreYouSureTitle: {
        en: "Delete Post",
        tr: "Gönderiyi Sil"
    },
    projectPostDeleteAreYouSureText: {
        en: "Are you sure to delete this post? This can not be undone.",
        tr: "Bu gönderiyi silmek istediğine emin misin? Bu işlem geri alınamaz."
    },
    projectPostDeleteAreYouSureConfirmLabel: {
        en: "Delete",
        tr: "Sil"
    },
    projectFeedPageEmptyLabel: {
        en: "There isn't any content in this feed",
        tr: "Bu akışta herhangi bir öge bulunmuyor"
    },
    projectFeedPostsTitle: {
        en: "Posts",
        tr: "Gönderiler"
    },
    projectPostCommentCountLabel: {
        en: "${number} Comments",
        tr: "${number} Yorum"
    },
    projectPostCommentListEmptyLabel: {
        en: "No comments found.",
        tr: "Hiçbir yorum bulunamadı."
    },
    projectPostCommentListTitle: {
        en: "Comments",
        tr: "Yorumlar"
    },
    projectPostCommentPolicyType_WORKSPACE_ADMINS: {
        en: "Workspace Admins",
        tr: "Çalışma Alanı Yöneticileri"
    },
    projectPostCommentPolicyType_PROJECT_LEAD: {
        en: "Project Lead",
        tr: "Proje Lideri"
    },
    projectPostCommentPolicyType_PROJECT_TEAM_ADMINS: {
        en: "Project Team Admins",
        tr: "Proje Takım Yöneticileri"
    },
    projectPostCommentPolicyType_PROJECT_TEAM_MEMBERS: {
        en: "Project Team Members",
        tr: "Proje Takım Üyeleri"
    },
    projectPostCommentPolicyType_WORKSPACE_MEMBERS: {
        en: "Workspace Members",
        tr: "Çalışma Alanı Üyeleri"
    },
    projectPostCommentPolicyType_ANY_LOGGED_IN_USER: {
        en: "Every Jinear Member",
        tr: "Tüm Jinear Üyeleri"
    },
    projectPostCommentPolicyType_WORKSPACE_ADMINS_info: {
        en: "Only workspace admins can comment feed posts.",
        tr: "Yanlızca çalışma alanı yöneticileri gönderilere yorum yapabilir."
    },
    projectPostCommentPolicyType_PROJECT_LEAD_info: {
        en: "Only project lead can comment feed posts.",
        tr: "Yanlızca proje lideri gönderilere yorum yapabilir."
    },
    projectPostCommentPolicyType_PROJECT_TEAM_ADMINS_info: {
        en: "Only project team admins can comment feed posts",
        tr: "Yanlızca proje takım yöneticileri gönderilere yorum yapabilir."
    },
    projectPostCommentPolicyType_PROJECT_TEAM_MEMBERS_info: {
        en: "Only project team members can comment feed posts.",
        tr: "Yanlızca proje proje takım üyeleri gönderilere yorum yapabilir."
    },
    projectPostCommentPolicyType_WORKSPACE_MEMBERS_info: {
        en: "Workspace members can comment feed posts.",
        tr: "Yanlızca proje çalışma alanı üyeleri gönderilere yorum yapabilir."
    },
    projectPostCommentPolicyType_ANY_LOGGED_IN_USER_info: {
        en: "Every Jinear member can comment posts.",
        tr: "Tüm Jinear üyeleri gönderilere yorum yapabilir"
    },
    projectPostCommentPolicyTypeSectionTitle: {
        en: "Allow Post Comments From",
        tr: "Gönderi Yorumlarına İzin Ver"
    },
    projectPostCommentPolicyTypeSectionText: {
        en: "You can change who can comment posts.",
        tr: "Gönderilere kimin yorum yapabileceğini ayarlayabilirsiniz."
    },
    projectLogoSectionTitle: {
        en: "Project Logo",
        tr: "Proje Logosu"
    },
    projectLogoSectionText: {
        en: "You can set a logo for your project. This logo will shown on feed page header.",
        tr: "Projenize bir logo atayın. Logo akış sayfasının üst tarafında görünecektir."
    },
    homePageMobileAppSectionTitle: {
        en: "Easy Access on Browser, Mobile or PWA!",
        tr: "Tarayıcınızda, Mobilde veya PWA ile Hemen Erişin!"
    },
    homePageMobileAppSectionAbout: {
        en: `To get started with the Jinear, just log in at <a href={'https://jinear.co'}>jinear.co</a>. It'll open right in your browser! Jinear is also available as native mobile app or as a Progressive Web App (PWA).`,
        tr: `Jinear'ı kullanmaya başlamak için sadece <a href="{'https://jinear.co'}">jinear.co</a> adresinden giriş yapmanız yeterli. Tarayıcınızda kullanabilirsiniz. Jinear ayrıca mobil uygulama veya Progresif Web Uygulaması (PWA) olarak da kullanılabilir.`
    },
    landingPageFeature1: {
        en: "Build projects together.",
        tr: "Projeleri birlikte inşa edin."
    },
    landingPageFeature1Text: {
        en: "Plan, assign, and track work across your team. Your project data stays on your server.",
        tr: "Ekibiniz genelinde iş planlayın, atayın ve takip edin. Proje verileriniz sunucunuzda kalır."
    },
    landingPageFeature1Sub1Title: {
        en: "Tasks & To-Dos",
        tr: "Görevler ve Yapılacaklar"
    },
    landingPageFeature1Sub1Text: {
        en: "Tackle any project, big or small",
        tr: "Her ölçekte projeyi başarıyla yönetin"
    },
    landingPageFeature1Sub2Title: {
        en: "Files, attached locally",
        tr: "Yerel olarak eklenmiş dosyalar"
    },
    landingPageFeature1Sub2Text: {
        en: "Files stored on your server, right next to the task",
        tr: "Dosyalar sunucunuzda, ilgili görevin yanında saklanır"
    },
    landingPageFeature1Sub3Title: {
        en: "Comments",
        tr: "Yorumlar"
    },
    landingPageFeature1Sub3Text: {
        en: "Eliminate any chance for misunderstandings",
        tr: "Yanlış anlaşılma ihtimalini ortadan kaldırın"
    },
    landingPageFeature1AlternativeTo: {
        en: "Self-hosted alternative to:",
        tr: "Bunlara kendi sunucunuzdan alternatif:"
    },
    landingPageFeature2: {
        en: "Manage time, privately.",
        tr: "Zamanı gizlilikle yönetin."
    },
    landingPageFeature2Text: {
        en: "View deadlines and project timelines alongside your calendar events. Stays on your server. Syncs with Google or Apple Calendar(one way) optionally.",
        tr: "Son tarihleri ve proje zaman çizelgelerini takvim etkinliklerinizle birlikte görüntüleyin. Sunucunuzda kalır. İsteğe bağlı olarak Google veya Apple Takvim(tek yönlü) ile senkronize olur."
    },
    landingPageFeature2Sub1Title: {
        en: "Turn to-dos into daily action plans",
        tr: "Yapılacakları günlük işlere dönüştürün"
    },
    landingPageFeature2Sub1Text: {
        en: "Tasks at your fingertips. See what's next or who's up for the next priority.",
        tr: "Sırada ne olduğunu veya bir sonraki önceliğe kimin odaklanacağını görün."
    },
    landingPageFeature2Sub2Title: {
        en: "Detailed Calendar Experience",
        tr: "Detaylı Takvim Deneyimi"
    },
    landingPageFeature2Sub2Text: {
        en: "View tasks and deadlines in a streamlined, detailed calendar for easy planning.",
        tr: "Kolay planlama için görevleri ve son teslim tarihlerini düzenli, ayrıntılı bir takvimde görüntüleyin."
    },
    landingPageFeature2Sub3Title: {
        en: "Work with your existing tools",
        tr: "Mevcut araçlarınızla çalışın"
    },
    landingPageFeature2Sub3Text: {
        en: "Sync tasks with Apple or Google Calendar. Everything in one place.",
        tr: "Apple veya Google Takvimi ile görevleri senkronize edin. Her şey tek bir yerde."
    },
    landingPageFeature2AlternativeTo: {
        en: "Self-hosted alternative to:",
        tr: "Bunlara kendi sunucunuzdan alternatif:"
    },
    landingPageFeatureChat: {
        en: "Chat without the surveillance.",
        tr: "Gözetlenmeden konuşun."
    },
    landingPageFeatureChatText: {
        en: "Real-time channels and DMs, linked directly to your tasks. All conversations stay inside your own infrastructure.",
        tr: "Görevlerinizle doğrudan bağlantılı gerçek zamanlı kanallar ve DM'ler. Tüm konuşmalar kendi altyapınızın içinde kalır."
    },
    landingPageFeatureChatSub1Title: {
        en: "Organized Channels",
        tr: "Düzenli <br> Kanallar"
    },
    landingPageFeatureChatSub1Text: {
        en: "Keep project discussions on your own network",
        tr: "Proje tartışmalarını kendi ağınızda tutun"
    },
    landingPageFeatureChatSub2Title: {
        en: "Direct <br> Messaging",
        tr: "Doğrudan <br> Mesajlaşma"
    },
    landingPageFeatureChatSub2Text: {
        en: "Quick 1:1s for fast decision making",
        tr: "Hızlı karar alma için seri 1:1 görüşmeler"
    },
    landingPageFeatureChatSub3Title: {
        en: "Context <br> First",
        tr: "Önce <br> Bağlam"
    },
    landingPageFeatureChatSub3Text: {
        en: "Link tasks directly into the chat",
        tr: "Görevleri doğrudan sohbete bağlayın"
    },
    landingPageFeatureChatAlternativeTo: {
        en: "Self-hosted alternative to:",
        tr: "Bunlara kendi sunucunuzdan alternatif:"
    },
    landingPageFeatureStorage: {
        en: "Files that actually belong to your team.",
        tr: "Dosyalar gerçekten sizin."
    },
    landingPageFeatureStorageText: {
        en: "Upload, share, and control access with granular permissions. Files are stored directly on your server, not shipped off to someone else’s cloud.",
        tr: "Ayrıntılı izinlerle yükleyin, paylaşın ve erişimi kontrol edin. Dosyalar doğrudan kendi sunucunuzda saklanır, başkasının bulutuna gönderilmez."
    },
    landingPageFeatureStorageSub1Title: {
        en: "Granular Access",
        tr: "Ayrıntılı Erişim Kontrolü"
    },
    landingPageFeatureStorageSub1Text: {
        en: "Control exactly who can view, edit, or download.",
        tr: "Kimin görüntüleyip düzenleyebileceğini, kimin indirebileceğini siz belirleyin."
    },
    landingPageFeatureStorageSub2Title: {
        en: "Centralized Assets",
        tr: "Merkezi Dosya Deposu"
    },
    landingPageFeatureStorageSub2Text: {
        en: "No more 'Where is that file?' It's on your server, in the project folder.",
        tr: "'O dosya nerede?' endişesi yok. Sunucunuzda, proje klasöründe."
    },
    landingPageFeatureStorageSub3Title: {
        en: "Secure & Accessible",
        tr: "Güvenli ve Erişilebilir"
    },
    landingPageFeatureStorageSub3Text: {
        en: "Fast, available across devices, and only you can access it.",
        tr: "Hızlı, cihazlar arasında erişilebilir ve yalnızca siz erişebilirsiniz."
    },
    landingPageFeatureStorageAlternativeTo: {
        en: "Self-hosted alternative to:",
        tr: "Bunlara kendi sunucunuzdan alternatif:"
    },
    landingPageStartFreeTitle: {
        en: "Get started with a <br> <div style='padding: 8px 0'><mark>Free account with no time limit</mark></div>",
        tr: "Zaman sınırı olmadan <br> <div style='padding: 8px 0'><mark> ücretsiz bir hesapla başlayın </mark></div>"
    },
    landingPageStartFreeTitle2: {
        en: "Upgrade to Pro anytime, Risk Free!",
        tr: "İstediğiniz zaman Pro'ya yükseltin, Sıfır Risk!"
    },
    landingPageStartFreeText: {
        en: "Jinear is free for up to 2 people with unlimited projects. As your business grows, upgrade the subscription to Pro Plan. <br> <br> <a href='/register'><b>Give It a Try!</b></a>",
        tr: "Jinear, sınırsız proje ile 2 kişiye kadar ücretsizdir. İşletmeniz büyüdükçe, aboneliğinizi Pro Plan'a yükseltin. <br> <br> <a href='/register'><b>Hemen Deneyin!</b></a>"
    },
    landingPageHeroFeature1Title: {
        en: "Your tasks. Your server.",
        tr: "Kendi görevleriniz, kendi sunucunuz."
    },
    landingPageHeroFeature1Text: {
        en: "Full task management running on your infrastructure",
        tr: "Kendi altyapınızda çalışan eksiksiz görev yöneticisi"
    },
    landingPageHeroFeature2Title: {
        en: "Full visibility. Full control.",
        tr: "Eksiksiz görünürlük. Tam kontrol."
    },
    landingPageHeroFeature2Text: {
        en: "See what your team is up to, privately",
        tr: "Özel olarak ekip takibi"
    },
    landingPageHeroFeature3Title: {
        en: "Deadlines. Privately tracked.",
        tr: "Son tarihler. Gizlilikle takip edilir."
    },
    landingPageHeroFeature3Text: {
        en: "Calendar and scheduling that stays on your server",
        tr: "Kendi sunucunuzda, kendi takviminiz"
    },
    landingPageHeroFeature4Title: {
        en: "One place. Yours.",
        tr: "Size ait olan tek bir yer."
    },
    landingPageHeroFeature4Text: {
        en: "Complete overview of your workspace, no third parties",
        tr: "Üçüncü taraf olmadan çalışma alanına kapsamlı bakış"
    },
    landingPageFooterPricing: {
        en: "Pricing",
        tr: "Fiyatlandırma"
    },
    landingPageFooterTerms: {
        en: "Terms & Conditions",
        tr: "Şartlar & Koşullar"
    },
    landingPageFooterAccess: {
        en: "Access",
        tr: "Erişim"
    },
    landingPageFooterAccessBrowser: {
        en: "Browser",
        tr: "Tarayıcı"
    },
    deleteProjectCustomDomainAreYouSureTitle: {
        en: "Delete Custom Project Domain",
        tr: "Proje Alan Adını Sil"
    },
    deleteProjectCustomDomainAreYouSureText: {
        en: "Are you sure to delete this project custom domain? You can alway re-add this domain. Service distruptions may happen.",
        tr: "Bu yorumu proje alan adını silmek istediğinize emin misiniz? Alan adını tekrar ekleyebilirsiniz. Servis kesintileri yaşanabilir."
    },
    deleteProjectCustomDomainAreYouSureDeleteButton: {
        en: "Delete",
        tr: "Sil"
    },
    projectAddNewCustomDomainButton: {
        en: "Add Custom Domain",
        tr: "Alan Adı Ekle"
    },
    newCustomProjectDomainModalTitle: {
        en: "Add Custom Project Domain",
        tr: "Proje Alan Adı Ekle"
    },
    newCustomProjectDomainModalText: {
        en: "You can access your project feed from your own domain.",
        tr: "Proje akışına kendi alan adınız altından ulaşabilirsiniz."
    },
    newCustomProjectDomainModalDomainLabel: {
        en: "Domain",
        tr: "Alan Adı"
    },
    newCustomProjectDomainModalBlogPostCheckOut: {
        en: "Check out our how you do it on our blog post.",
        tr: "Bunu nasıl yapacağınızı blog yazımızda inceleyin."
    },
    newCustomProjectDomainModalDomainNotValid: {
        en: "Domain name is not valid",
        tr: "Alan adı geçersiz"
    },
    newCustomProjectDomainModalAddDomain: {
        en: "Add",
        tr: "Ekle"
    },
    projectFeedUrlCustomDomainWaitingDNS: {
        en: "Waiting DNS Configuration",
        tr: "DNS Ayarları Bekleniyor"
    },
    projectFeedUrlCustomDomainWaitingDNSInfo: {
        en: "Jinear checks DNS configurations regularly. This may take a while after you completed your setup.",
        tr: "Jinear DNS ayarlarını aralıklarla kontrol edecek. Ayarlarınızı yaptıktan sonra etki etmesi biraz vakit alabilir."
    },
    passwordChangeModalTitle: {
        en: "Change Password",
        tr: "Şifreni Değiştir"
    },
    passwordChangeModalTitleSetPassword: {
        en: "Set Password",
        tr: "Şifreni Belirle"
    },
    feedbackModalTitle: {
        en: "Feedback & Suggestion",
        tr: "Geri Bildirim & Öneriler"
    },
    feedbackModalSubTitle: {
        en: "Your feedback shapes Jinear. What’s on your mind?",
        tr: "Görüşleriniz Jinear'a yön veriyor. Aklınızdakileri bizimle paylaşın."
    },
    feedbackModalContactMail: {
        en: "How can we reach you?",
        tr: "Size nasıl ulaşabiliriz?"
    },
    feedbackModalSubmit: {
        en: "Submit",
        tr: "Gönder"
    },
    feedbackModalPleaseProvideDetail: {
        en: "Please provide details",
        tr: "Lütfen bir açıklama girin"
    },
    sideMenuFilesTitle: {
        en: "Workspace Files",
        tr: "Çalışma Alanı Dosyaları"
    },
    sideMenuFilesUpload: {
        en: "Upload",
        tr: "Yükle"
    },
    sideMenuFilesCreateFolder: {
        en: "New Folder",
        tr: "Yeni Klasör"
    },
    sideMenuFilesAllFiles: {
        en: "All Files",
        tr: "Tüm Dosyalar"
    },
    sideMenuFilesRecentFiles: {
        en: "Recent",
        tr: "En Yeni"
    },
    sideMenuFilesImageFiles: {
        en: "Images",
        tr: "Görseller"
    },
    sideMenuFilesDocumentFiles: {
        en: "Documents",
        tr: "Doküman"
    },
    sideMenuSharedFiles: {
        en: "Shared",
        tr: "Paylaşımlar"
    },
    sideMenuDeletedFiles: {
        en: "Deleted",
        tr: "Silinenler"
    },
    sideMenuTaskFilesTitle: {
        en: "Task Attachments",
        tr: "Görev Ekleri"
    },
    sideMenuTaskFilesFavorites: {
        en: "Favorites",
        tr: "Favoriler"
    },
    folderHeaderActionButtonUpload: {
        en: "Upload",
        tr: "Yükle"
    },
    folderHeaderActionButtonNewFolder: {
        en: "New Folder",
        tr: "Yeni Klasör"
    },
    folderHeaderActionButtonShare: {
        en: "Share Folder",
        tr: "Klasörü Paylaş"
    },
    folderBreadcrumbHome: {
        en: "Home",
        tr: "Ana Dizin"
    },
    materialListRowTitleName: {
        en: "Name",
        tr: "İsim"
    },
    materialListRowTitleSize: {
        en: "Size",
        tr: "Boyut"
    },
    materialListRowOwner: {
        en: "Owner",
        tr: "Oluşturan"
    },
    materialListRowAccess: {
        en: "Access",
        tr: "Erişim"
    },
    materialListRowTitleCreated: {
        en: "Date Created",
        tr: "Oluşturma"
    },
    materialListRowTitleLastUpdate: {
        en: "Date Modified",
        tr: "Son Değiştirme"
    },
    newMaterialFolderModalTitle: {
        en: "New Folder",
        tr: "Yeni Klasör"
    },
    newMaterialFolderModalText: {
        en: "Please provide a name for folder",
        tr: "Klasör için yeni bir isim gir"
    },
    materialFolderPickerModalTitle: {
        en: "Pick Folder",
        tr: "Klasör Seç"
    },
    materialFolderPickerModalCancel: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    materialFolderPickerModalSelect: {
        en: "Select Current Folder",
        tr: "Şu Anki Dosyayı Seç"
    },
    materialFolderPickerModalFolderEmpty: {
        en: "Current folder doesn't contain any folder.",
        tr: "Şu anki klasör başka klasör içermiyor."
    },
    materialFolderPickerModalMoveTitle: {
        en: "Move Item",
        tr: "Dosyayı Taşımak için Klasör seç"
    },
    materialRowMoveButtonTooltip: {
        en: "Move Item",
        tr: "Taşı"
    },
    materialRowChangeNameButtonTooltip: {
        en: "Rename",
        tr: "Yeniden Adlandır"
    },
    materialRowChangeAccessButtonTooltip: {
        en: "Change Access",
        tr: "Erişim Ayarları"
    },
    renameMaterialModalTitle: {
        en: "Rename File",
        tr: "Yeniden Adlandır"
    },
    renameMaterialModalText: {
        en: "Please provide a name new name for file.",
        tr: "Dosya için yeni bir isim girin."
    },
    materialRowDeleteButtonTooltip: {
        en: "Delete",
        tr: "Sil"
    },
    materialRowCopyLinkButtonTooltip: {
        en: "Copy Link",
        tr: "Linki Kopyala"
    },
    uploadStatusModalTitle: {
        en: "Upload Statuses",
        tr: "Yükleme Durumları"
    },
    uploadStatusModalCancelAll: {
        en: "Cancel All",
        tr: "Tümünü i̇ptal et"
    },
    uploadStatusModalClose: {
        en: "Close",
        tr: "Kapat"
    },
    materialPermanentlyDeleteAreYouSureTitle: {
        en: "Permanently Delete",
        tr: "Kalıcı Olarak Sil"
    },
    materialPermanentlyDeleteAreYouSureText: {
        en: "Are you sure to permanently delete this file? You can not recover this file later.",
        tr: "Bu dosyayı kalıcı olarak silmek istediğine emin misin? Daha sonra geri getiremeyeceksiniz."
    },
    materialPermanentlyDeleteAreYouSureConfirmLabel: {
        en: "Delete Permanently",
        tr: "Kalıcı Olarak Sil"
    },
    materialListRowAccessWorkspaceMembersTooltip: {
        en: "All Workspace Members",
        tr: "Tüm Çalışma Alanı Üyeleri"
    },
    materialListRowAccessAnyoneWithTheLinkTooltip: {
        en: "Anyone With Link",
        tr: "Linke Erişen Herkes"
    },
    materialListRowAccessGrainedTooltip: {
        en: "Selected People With Access",
        tr: "Belirli Kişiler"
    },
    materialListRowAccessOnlyYouTooltip: {
        en: "Only You",
        tr: "Yalnızca Siz"
    },
    materialListRowGrainedAccessAccountCount: {
        en: "{number} User(s)",
        tr: "{number} Kişi"
    },
    materialDropToUploadText: {
        en: "Drop files to upload",
        tr: "Yüklemek için dosyaları bırak"
    },
    folderHeaderTitleHome: {
        en: "Main Directory",
        tr: "Ana Dizin"
    },
    folderHeaderTitleDefault: {
        en: "Directory",
        tr: "Dizin"
    },
    materialAccessChangeModalTitle: {
        en: "Change Material Access",
        tr: "Dosya Erişimini Değiştir"
    },

    materialAccessType_WORKSPACE_MEMBERS_info: {
        en: "All workspace members can access this file.",
        tr: "Tüm çalışma alanı üyeleri bu dosyaya erişebilir."
    },
    materialAccessType_ANYONE_WITH_LINK_info: {
        en: "Anyone with the link can access this file.",
        tr: "Bağlantıya sahip herkes bu dosyaya erişebilir."
    },
    materialAccessType_GRAINED_info: {
        en: "Only selected people can access this file.",
        tr: "Yalnızca belirli kişiler bu dosyaya erişebilir."
    },
    materialAccessType_OWNER_ONLY_info: {
        en: "Only you can access this file.",
        tr: "Bu dosyaya yalnızca siz erişebilirsiniz."
    },
    materialAccessType_OWNER_ONLY_info_SpesificUser: {
        en: "Only {user} can access this file.",
        tr: "Bu dosyaya yalnızca {user} erişebilir."
    },
    materialAccessListMembersTitle: {
        en: "Choose who can access",
        tr: "Erişebilecek üyeleri seçin"
    },
    materialAccessTypeSectionTitle: {
        en: "Who can access",
        tr: "Kimler erişebilir"
    },
    materialAccessTypeOwnerOnlyLabel: {
        en: "Only Owner",
        tr: "Yalnızca Oluşturan"
    },
    materialAccessListAdd: {
        en: "Add",
        tr: "Ekle"
    },
    materialAccessListRevoke: {
        en: "Revoke",
        tr: "Kaldır"
    },
    materialAccessListOwner: {
        en: "Owner",
        tr: "Oluşturan"
    },
    materialAccessUpdated: {
        en: "File access updated successfully.",
        tr: "Dosya erişimi başarıyla güncellendi."
    },
    materialRowCopyLinkCopiedToast: {
        en: "Link copied",
        tr: "Link kopyalandı"
    },
    workspaceLimitQuotaText: {
        en: "Using {usage} ({percentage}) of {limit}",
        tr: "{usage} ({percentage}) / {limit} kullanılıyor."
    },

    // Navbar
    homescreenNavSelfHosting: {
        en: "Self-Hosting",
        tr: "Kendi Sunucun"
    },

    // CallToAction
    homescreenCtaSelfHostLabel: {
        en: "Self-host",
        tr: "Kendi sunucuna kur"
    },
    homescreenCtaCloudLabel: {
        en: "Cloud",
        tr: "Bulut"
    },
    homescreenDeployFree: {
        en: "Deploy Free",
        tr: "Ücretsiz Kur"
    },
    homescreenTryCloud: {
        en: "Try Cloud Version",
        tr: "Bulut Sürümünü Dene"
    },

    // SocialProofBar
    landingPageProofMit: {
        en: "AGPL-3.0 Licensed",
        tr: "AGPL-3.0 Lisanslı"
    },
    landingPageProofDocker: {
        en: "Docker-based",
        tr: "Docker tabanlı"
    },
    landingPageProofOneCommand: {
        en: "One-command install",
        tr: "Tek komutla kur"
    },
    landingPageProofSelfHostable: {
        en: "Self-hostable",
        tr: "Kendi sunucuna kur"
    },
    landingPageProofOpenSource: {
        en: "Open source",
        tr: "Açık kaynak"
    },

    // ProblemBar
    landingPageProblemEyebrow: {
        en: "The problem with SaaS",
        tr: "SaaS'ın Sorunu"
    },
    landingPageProblemTitle: {
        en: "Your team's most sensitive work lives on someone else's server.",
        tr: "Takımınızın en kritik verileri başkasının sunucusunda duruyor."
    },
    landingPageProblem1Title: {
        en: "Prices keep going up",
        tr: "Fiyatlar sürekli artıyor"
    },
    landingPageProblem1Text: {
        en: "Per-seat pricing adds up as teams grow, and costs tend to increase with each renewal.",
        tr: "Ekip büyüdükçe kişi başı maliyetler de artıyor. Her yenileme döneminde fiyatların yükselmesi artık alışılageldik."
    },
    landingPageProblem2Title: {
        en: "Your data, their servers",
        tr: "Verileriniz, onların sunucuları"
    },
    landingPageProblem2Text: {
        en: "Most project tools store your data on their servers. You're relying on their security practices and their policies.",
        tr: "Çoğu proje aracı verilerinizi kendi sunucularında saklar. Güvende olup olmadığı tamamen onların güvenlik anlayışına kalıyor."
    },
    landingPageProblem3Title: {
        en: "Vendor lock-in is real",
        tr: "Tedarikçi bağımlılığı gerçek"
    },
    landingPageProblem3Text: {
        en: "Pricing changes. Services get acquired or discontinued. If your data is hard to export, moving on is painful.",
        tr: "Fiyatlar değişir. Şirketler el değiştirir ya da kapanır. Verilerinizi çıkarmak güçse, başka bir yere geçmek de öyle olur."
    },

    // SelfHostHero
    landingPageSelfHostEyebrow: {
        en: "// deploy in under 5 minutes",
        tr: "// 5 dakikadan kısa sürede kur"
    },
    landingPageSelfHostTitle1: {
        en: "Everything your team needs.",
        tr: "Takımınızın ihtiyacı olan her şey"
    },
    landingPageSelfHostTitle2: {
        en: "On your infrastructure.",
        tr: "kendi altyapınızda"
    },
    landingPageSelfHostText: {
        en: "Jinear ships as a single Docker Compose stack. Point it at your domain, run one command, and you're live. Updates are a one-liner. Backups are yours.",
        tr: "Jinear tek bir Docker Compose paketiyle gelir. Alan adınızı girin, tek komut çalıştırın, sisteminiz hazır. Güncellemek için tek satır yeterli; yedekler sizde."
    },
    landingPageSelfHostFeature1Title: {
        en: "Your storage",
        tr: "Sizin depolama alanınız"
    },
    landingPageSelfHostFeature1Text: {
        en: "File storage is bundled into the Docker stack using MinIO. No external services needed, the files live on your disk.",
        tr: "Dosya depolama, MinIO kullanılarak Docker paketine dahildir. Harici bir servise gerek yoktur ve dosyalar kendi diskinizde tutulur."
    },
    landingPageSelfHostFeature2Title: {
        en: "Your backups",
        tr: "Sizin yedekleriniz"
    },
    landingPageSelfHostFeature2Text: {
        en: "Automated daily database backups included. You set the retention, you keep the files.",
        tr: "Otomatik günlük veritabanı yedekleme dahildir. Saklama süresini siz belirlersiniz, yedekler sizde kalır."
    },
    landingPageSelfHostFeature3Title: {
        en: "Any cloud or bare metal",
        tr: "İster bulut sağlayıcı ister fiziksel sunucu"
    },
    landingPageSelfHostFeature3Text: {
        en: "DigitalOcean, Hetzner, AWS, your own rack. If it runs Docker, it runs Jinear.",
        tr: "DigitalOcean, Hetzner, AWS, kendi sunucunuz. Docker çalışıyorsa, Jinear çalışır."
    },

    // HeroFeatures section header
    landingPageHeroFeaturesEyebrow: {
        en: "What you get",
        tr: "Kazanımlarınız"
    },
    landingPageHeroFeaturesTitle: {
        en: "A complete suite, fully under your roof.",
        tr: "Kendi sunucunuzda, eksiksiz bir paket."
    },

    // ComplianceSection
    landingPageComplianceEyebrow: {
        en: "Built for teams that take compliance seriously",
        tr: "Uyumluluğu ciddiye alan ekipler için"
    },
    landingPageComplianceTitle: {
        en: "GDPR ready. Audit-ready. Actually private.*",
        tr: "GDPR uyumlu. Denetime hazır. Gerçekten özel.*"
    },
    landingPageCompliance1Title: {
        en: "GDPR compliant by design",
        tr: "Tasarım gereği GDPR uyumlu"
    },
    landingPageCompliance1Text: {
        en: "Data stays in whatever region you deploy to. No third-party processors to declare.",
        tr: "Veriler, sunucuyu nerede çalıştırırsanız o bölgede kalır. GDPR kapsamında beyan gerektiren üçüncü taraf işlemci yok."
    },
    landingPageCompliance2Title: {
        en: "Full audit trail",
        tr: "Tam denetim izi"
    },
    landingPageCompliance2Text: {
        en: "Complete access to your own logs, database, and backups. No black boxes.",
        tr: "Kendi günlüklerinize, veritabanınıza ve yedeklerinize tam erişim. Kara kutu yok."
    },
    landingPageCompliance3Title: {
        en: "Zero telemetry",
        tr: "Sıfır telemetri"
    },
    landingPageCompliance3Text: {
        en: "No usage analytics, no error reporting, no data sent back to us. What happens on your server stays on your server.",
        tr: "Kullanım analitiği yok, hata takibi yok, bize gönderilen hiçbir veri yok. Sunucunuzda ne olursa sizde kalır."
    },
    landingPageComplianceNote: {
        en: "* These apply to self-hosted installs. The cloud version is a standard hosted service, your data lives on our servers, like any SaaS.",
        tr: "* Bunlar kendi sunucunuza kurulum için geçerlidir. Bulut sürümü diğer SaaS hizmetleri gibi çalışır ve verileriniz bizim sunucularımızda tutulur."
    },

    // ComparisonSection
    landingPageComparisonTitle: {
        en: "Two ways to run Jinear.",
        tr: "Jinear'ı çalıştırmanın iki yolu."
    },
    landingPageComparisonSubtitle: {
        en: "Pick what works for your team.",
        tr: "Ekibinize uygun olanı seçin."
    },
    landingPageComparisonNote: {
        en: "* Data migration between cloud and self-hosted is not supported yet.",
        tr: "* Bulut ve kendi sunucunuz arasında veri geçişi henüz desteklenmemektedir."
    },
    landingPageComparisonRow1Label: {en: "Setup time", tr: "Kurulum süresi"},
    landingPageComparisonRow1Cloud: {en: "Instant", tr: "Anında"},
    landingPageComparisonRow1Self: {en: "~5 min", tr: "~5 dk"},
    landingPageComparisonRow2Label: {en: "Data location", tr: "Veri konumu"},
    landingPageComparisonRow2Cloud: {en: "Our servers", tr: "Geliştiricinin sunucuları"},
    landingPageComparisonRow2Self: {en: "Your servers", tr: "Sizin sunucularınız"},
    landingPageComparisonRow3Label: {en: "Price", tr: "Fiyat"},
    landingPageComparisonRow3Cloud: {en: "Free / Pro", tr: "Ücretsiz / Pro"},
    landingPageComparisonRow3Self: {en: "Free forever", tr: "Sonsuza kadar ücretsiz"},
    landingPageComparisonRow4Label: {en: "Maintenance", tr: "Bakım"},
    landingPageComparisonRow4Cloud: {en: "We handle it", tr: "Geliştirici halleder"},
    landingPageComparisonRow4Self: {en: "You handle it", tr: "Siz halledersiniz"},
    landingPageComparisonRow5Label: {en: "Compliance control", tr: "Uyumluluk kontrolü"},
    landingPageComparisonRow5Cloud: {en: "Standard", tr: "Standart"},
    landingPageComparisonRow5Self: {en: "Full", tr: "Tam"},
    landingPageComparisonRow6Label: {en: "Updates", tr: "Güncellemeler"},
    landingPageComparisonRow6Cloud: {en: "Automatic", tr: "Otomatik"},
    landingPageComparisonRow6Self: {en: "One command", tr: "Tek komut"},
    landingPageComparisonCloud: {
        en: "☁️ Jinear Cloud",
        tr: "☁️ Jinear Bulut"
    },
    landingPageComparisonSelfHosted: {
        en: "🖥️ Self-Hosted",
        tr: "🖥️ Kendi Sunucunuz"
    },

    // OpenSourceSection
    landingPageOpenSourceEyebrow: {
        en: "Fully transparent",
        tr: "Şeffaf"
    },
    landingPageOpenSourceTitle: {
        en: "Homemade. Open source.",
        tr: "Ev yapımı. Açık kaynak."
    },
    landingPageOpenSourceText: {
        en: "I'm Çağdaş. I built this for friends and family. We actively use it. Every feature in jinear is developed because we needed them. I open source it so it might help you too. Run it, modify it, do whatever you need with it.",
        tr: "Ben Çağdaş. Jinear'ı kendim, eşim ve dostlarım için yaptım ve aktif olarak kullanıyoruz. Açık kaynak yaptım işinize yarıyorsa sizde istediğiniz gibi kullanabilirsiniz."
    },
    landingPageOpenSourceStar: {
        en: "Drop a star on GitHub or GitLab.",
        tr: "GitHub yada GitLab üzerinden repoyu favla."
    },

    // BottomCta
    landingPageBottomCtaTitle: {
        en: "Start using Jinear",
        tr: "Jinear'ı kullanmaya başlayın"
    },
    landingPageBottomCtaDeployTitle: {
        en: "Deploy it yourself",
        tr: "Kendiniz kurun"
    },
    landingPageBottomCtaDeployText: {
        en: "Free to self-host under AGPL-3.0. Your servers, your data.",
        tr: "AGPL-3.0 lisansı ile ücretsiz. Kendi sunucunuzda kendi veriniz."
    },
    landingPageBottomCtaDeployBtn: {
        en: "Read the install guide",
        tr: "Kurulum kılavuzunu oku"
    },
    landingPageBottomCtaCloudTitle: {
        en: "Start on the cloud",
        tr: "Bulutta başlayın"
    },
    landingPageBottomCtaCloudText: {
        en: "Free for up to 2 people. No credit card.",
        tr: "2 kişiye kadar ücretsiz. Kredi kartı gerekmez."
    },
    landingPageBottomCtaCloudBtn: {
        en: "Create a free account",
        tr: "Ücretsiz hesap oluştur"
    },

    // Footer - Self-Hosting column
    landingPageFooterSelfHosting: {
        en: "Self-Hosting",
        tr: "Kendi Sunucunuz"
    },
    landingPageFooterInstallGuide: {
        en: "Install Guide",
        tr: "Kurulum Kılavuzu"
    },
    landingPageFooterDocs: {
        en: "Documentation",
        tr: "Dokümantasyon"
    },

    teamHomeTeamSettings: {
        en: "Team settings",
        tr: "Ekip ayarları"
    },

    mobileFabButtonCalendar: {
        en: "Calendars",
        tr: "Takvimler"
    },
    mobileFabButtonTasks: {
        en: "Teams",
        tr: "Ekipler"
    },
    mobileFabButtonFiles: {
        en: "Filters",
        tr: "Filtreler"
    },
    mobileFabButtonNotes: {
        en: "Notebooks",
        tr: "Notlar"
    },

    sideMenuYourWorkspaceNotes: {
        en: "Your Workspace Notes",
        tr: "Çalışma Alanı Notları"
    },
    sideMenuNewNote: {
        en: "New Note",
        tr: "Yeni Not"
    },
    sideMenuNewNotebook: {
        en: "New Notebook",
        tr: "Yeni Defter"
    },
    notebookNewNoteInNotebook: {
        en: "New note in this notebook",
        tr: "Bu defterde yeni not"
    },
    notePathNotebookFallback: {
        en: "Notebook",
        tr: "Defter"
    },
    sideMenuYourNotebooksTitle: {
        en: "Notebooks",
        tr: "Defterler"
    },
    sideMenuNoNotebook: {
        en: "There isn't any notebooks in this workspace.",
        tr: "Bu çalışma alanında hiçbir defter bulunmuyor."
    },
    notebookInitializeModalTitle: {
        en: "New Notebook",
        tr: "Yeni Defter"
    },
    notebookInitializeFormTitle: {
        en: "Title",
        tr: "Başlık"
    },
    notebookInitializeFormVisibility: {
        en: "Visibility",
        tr: "Görünürlük"
    },
    notebookInitializeFormCreate: {
        en: "Create",
        tr: "Oluştur"
    },
    notebookInitializeFormCancel: {
        en: "Cancel",
        tr: "İptal"
    },
    notebookVisibility_PRIVATE: {
        en: "Private",
        tr: "Gizli"
    },
    notebookVisibility_SHARED: {
        en: "Shared",
        tr: "Paylaşılan"
    },
    notebookVisibility_PUBLIC_WITHIN_WORKSPACE: {
        en: "Workspace Members",
        tr: "Çalışma Alanı Üyeleri"
    },
    notebookVisibilityDetail_PRIVATE: {
        en: "Only you can see this notebook and it's contents.",
        tr: "Bu defteri ve içeriğini yalnızca siz görebilirsiniz."
    },
    notebookVisibilityDetail_SHARED: {
        en: "Only invited members can see this notebook and it's contents.",
        tr: "Bu defteri ve içeriğini yalnızca davet edilen üyeler görebilir."
    },
    notebookVisibilityDetail_PUBLIC_WITHIN_WORKSPACE: {
        en: "Everyone in the workspace can see this notebook and it's contents.",
        tr: "Çalışma alanındaki herkes bu defteri ve içeriğini görebilir."
    },
    notebookSettingsGeneralSectionTitle: {
        en: "Notebook settings",
        tr: "Defter ayarları"
    },
    notebookSettingsGeneralSectionDescription: {
        en: "Update this notebook's title and who can see it.",
        tr: "Bu defterin başlığını ve kimlerin görebileceğini güncelleyin."
    },
    notebookSettingsTitleLabel: {
        en: "Title",
        tr: "Başlık"
    },
    notebookSettingsSaveButton: {
        en: "Save",
        tr: "Kaydet"
    },
    notebookSettingsSavedToast: {
        en: "Notebook settings saved.",
        tr: "Defter ayarları kaydedildi."
    },
    notebookSettingsMembersSectionTitle: {
        en: "Members",
        tr: "Üyeler"
    },
    notebookSettingsMembersSectionDescription: {
        en: "Manage who can access this shared notebook.",
        tr: "Bu paylaşılan deftere kimlerin erişebileceğini yönetin."
    },
    notebookSettingsMembersEmpty: {
        en: "No members added yet.",
        tr: "Henüz üye eklenmedi."
    },
    notebookSettingsAddMemberButton: {
        en: "Add",
        tr: "Ekle"
    },
    notebookSettingsMemberRemoveButton: {
        en: "Remove",
        tr: "Çıkar"
    },
    notebookSettingsMemberOwnerLabel: {
        en: "Owner",
        tr: "Sahip"
    },
    noteListLoadMore: {
        en: 'Load More',
        tr: 'Daha Fazla Getir'
    },
    noteListNoChildNotes: {
        en: 'No Notes',
        tr: 'Not Bulunmuyor'
    },
    newNoteTitle: {
        en: 'Title',
        tr: 'Başlık'
    },
    newNoteTitlePlaceholder: {
        en: 'New note',
        tr: 'Yeni not'
    },
    noteSyncStatusOffline: {
        en: 'Saved on this device. Will sync when online',
        tr: 'Bu cihazda kaydedildi. Bağlantı gelince eşitlenecek'
    },
    noteSyncStatusSavedLocally: {
        en: 'Saved on this device',
        tr: 'Bu cihazda kaydedildi'
    },
    noteSyncStatusSyncing: {
        en: 'Syncing…',
        tr: 'Eşitleniyor…'
    },
    noteSyncStatusSynced: {
        en: 'Synced',
        tr: 'Eşitlendi'
    },
    noteSyncStatusError: {
        en: 'Sync issue. Retrying',
        tr: 'Eşitleme sorunu. Yeniden deneniyor'
    },
    noteEditorNoteNotFound: {
        en: 'This note doesn\'t exist or you don\'t have access to it.',
        tr: 'Bu not bulunamadı ya da erişim yetkiniz yok.'
    },
    noteEditorActionBarPublish: {
        en: 'Publish',
        tr: 'Yayınla'
    },
    noteEditorActionBarSave: {
        en: 'Save',
        tr: 'Kaydet'
    },
    notebookDraftsTitle: {
        en: 'Drafts',
        tr: 'Taslaklar'
    },
    notebookEmptyStateTitle: {
        en: 'No notes yet',
        tr: 'Henüz not yok'
    },
    notebookEmptyStateText: {
        en: 'Create your first note to get started.',
        tr: 'Başlamak için ilk notunu oluştur.'
    },
    notebookDraftsPrivate: {
        en: 'Private',
        tr: 'Gizli'
    },
    notebookDraftsPrivateTooltip: {
        en: 'Only you can see your drafts',
        tr: 'Taslaklarınızı yanlızca siz görüntüleyebilirsiniz'
    },
    youCanNotMoveNotesUnderDrafts:{
        en: 'You can not move notes under drafts.',
        tr: 'Notları taslakların altına atamazsınız.'
    },
    dropNoteOnNotebookToMoveIt: {
        en: 'Drop the note on the notebook to move it there.',
        tr: 'Notu oraya taşımak için not defterinin üzerine bırakın.'
    },
    untitledNote: {
        en: 'Untitled',
        tr: 'Başlıksız'
    },
    taskLinkingNoteListTitle: {
        en: "Notes mentioning this task",
        tr: "Bu görevden bahseden notlar"
    },
    draftCouldNotBeSaved: {
        en: "Couldn't be saved, open to recover",
        tr: 'Kaydedilemedi, kurtarmak için aç'
    },
    emptyNotePlaceholder: {
        en: "Start typing. Use the toolbar above to format your text.",
        tr: "Yazmaya başla, biçimlendirmek için yukarıdaki araç çubuğunu kullan."
    },
    changeNoteNotebook: {
        en: "Change Notebook",
        tr: "Defteri Değiştir"
    },
    notebookPickerModalTitle: {
        en: "Select Notebook",
        tr: "Defter Seç"
    },
    notebookPickerModalEmpty: {
        en: "There isn't any notebooks in this workspace.",
        tr: "Bu çalışma alanında hiçbir defter bulunmuyor."
    },

    moveNoteToNotebookAreYouSureTitle: {
        en: "Move Note",
        tr: "Notu Taşı"
    },
    moveNoteToNotebookAreYouSureText: {
        en: "Are you sure move note to notebook \"{notebookTitle}\"? If there are any note under this note thoose will be moved too.",
        tr: "Bu notu \"{notebookTitle}\" defterine taşımak istediğinize emin misiniz? Notun altında herhangi bir not bulunuyorsa onlar da taşınacaktır."
    },
    moveNoteToNotebookAreYouSureConfirmLabel: {
        en: "Move",
        tr: "Taşı"
    },
    addNoteTag: {
        en: "Add Tag",
        tr: "Etiket Ekle"
    },
    addNoteTagRequiresNotebook: {
        en: "Tags belong to a notebook. Move this note to a notebook to add tags.",
        tr: "Etiketler bir deftere aittir. Etiket eklemek için bu notu bir deftere taşıyın."
    },
    noteTagPickerModalTitle: {
        en: "Select Tags",
        tr: "Etiket Seç"
    },
    noteTagPickerModalSearchOrCreatePlaceholder: {
        en: "Search or create tag...",
        tr: "Etiket ara veya oluştur..."
    },
    noteTagPickerModalEmptyState: {
        en: "There aren't any tags in this notebook yet. Type a name above to create one.",
        tr: "Bu defterde henüz hiç etiket yok. Oluşturmak için yukarıya bir isim yazın."
    },
    noteTagPickerModalNoMatch: {
        en: "No tags found",
        tr: "Hiçbir etiket bulunamadı"
    },
    noteTagPickerModalCreateTag: {
        en: "Create tag",
        tr: "Etiket oluştur"
    },
    noteTagPickerModalSelectButton: {
        en: "Select",
        tr: "Seç"
    },
    noteTagPickerModalCancelButton: {
        en: "Cancel",
        tr: "Vazgeç"
    },

    deleteNoteAreYouSureTitle: {
        en: "Delete Note",
        tr: "Notu Sil"
    },
    deleteNoteAreYouSureText: {
        en: "Are you sure to delete this note? Any notes under this will also be deleted. This action can not undone.",
        tr: "Bu notu silmek istediginize emin misiniz? Eğer bu notun altında başka notlar bulunuyorsa onlar da silinecektir. Bu işlem geri alınamaz. "
    },
    deleteNoteAreYouSureConfirmLabel: {
        en: "Delete Note",
        tr: "Notu Sil"
    },

    discardDraftNoteAreYouSureTitle: {
        en: "Discard Draft",
        tr: "Taslağı Sil"
    },
    discardDraftNoteAreYouSureText: {
        en: "Are you sure you want to discard this draft? It only exists on this device and cannot be recovered.",
        tr: "Bu taslağı silmek istediğinize emin misiniz? Taslak yalnızca bu cihazda bulunuyor ve geri alınamaz."
    },
    discardDraftNoteAreYouSureConfirmLabel: {
        en: "Discard Draft",
        tr: "Taslağı Sil"
    },

    adminLayoutBackToApp: {
        en: "Back to App",
        tr: "Uygulamaya Dön"
    },
    mainFeaturesMenuLabelInstanceSettings: {
        en: "Instance Settings",
        tr: "Instance Ayarları"
    },
    instanceSettingsSideMenuTitle: {
        en: "Instance Settings",
        tr: "Instance Ayarları"
    },
    instanceSettingsSideMenuGeneral: {
        en: "General Settings",
        tr: "Genel Ayarlar"
    },
    instanceSettingsGeneralTitle: {
        en: "General Settings",
        tr: "Genel Ayarlar"
    },
    instanceSettingsFlagGroupAuth: {
        en: "Authentication",
        tr: "Kimlik Doğrulama"
    },
    instanceSettingsFlagGroupWorkspace: {
        en: "Workspaces",
        tr: "Çalışma Alanları"
    },
    instanceSettingsFlagGroupIntegration: {
        en: "Integrations",
        tr: "Entegrasyonlar"
    },
    instanceFlagManagementDocsInfo: {
        en: "Most of the following features require additional config (Social sign in methods, email server configuration etc.). Check out docs for details.",
        tr: "Aşağıdaki özelliklerin çoğu ek yapılandırma gerektirir (Sosyal giriş yöntemleri, e-posta sunucusu yapılandırması vb.). Ayrıntılar için kurulum dökümanlarına göz atın."
    },
    instanceVersionSectionTitle: {
        en: "Version and Updates",
        tr: "Sürüm ve Güncellemeler"
    },
    instanceVersionCurrent: {
        en: "Running version",
        tr: "Çalışan sürüm"
    },
    instanceVersionUpToDate: {
        en: "This instance is up to date.",
        tr: "Bu kurulum güncel."
    },
    instanceVersionUnknown: {
        en: "No release information yet. It appears after the first update check.",
        tr: "Henüz sürüm bilgisi yok. İlk güncelleme kontrolünden sonra görünür."
    },
    instanceVersionUpdateAvailable: {
        en: "New version available",
        tr: "Yeni sürüm mevcut"
    },
    instanceVersionUpdateCommand: {
        en: "To update, run this in your install folder:",
        tr: "Güncellemek için kurulum klasörünüzde şunu çalıştırın:"
    },
    instanceVersionUpdateCheck: {
        en: "Daily update check",
        tr: "Günlük güncelleme kontrolü"
    },
    instanceVersionUsageReport: {
        en: "Anonymous usage report",
        tr: "Anonim kullanım raporu"
    },
    instanceVersionLastCheck: {
        en: "Last check",
        tr: "Son kontrol"
    },
    instanceVersionStatusOn: {
        en: "On",
        tr: "Açık"
    },
    instanceVersionStatusOff: {
        en: "Off",
        tr: "Kapalı"
    },
    instanceVersionTelemetryInfo: {
        en: "Both settings live in .env (TELEMETRY_UPDATE_CHECK, TELEMETRY_USAGE_REPORT). DO_NOT_TRACK=1 turns both off.",
        tr: "İki ayar da .env dosyasındadır (TELEMETRY_UPDATE_CHECK, TELEMETRY_USAGE_REPORT). DO_NOT_TRACK=1 ikisini de kapatır."
    },
    instanceVersionDocsLink: {
        en: "See every field that is sent",
        tr: "Gönderilen tüm alanları görün"
    },
    instanceFlagRegisterWithMail: {
        en: "Register with Email",
        tr: "Email ile Kayıt"
    },
    instanceFlagRegisterWithMailText: {
        en: "Lets anyone create an account with an email address and a password. Turn this off to close registration on this instance and add people only manually.",
        tr: "Herkesin email adresi ve şifre ile hesap oluşturmasına izin verir. Bu instance üzerinde kayıtları kapatmak ve kişileri yalnızca manuel eklemek için bunu kapatın."
    },
    instanceFlagForgotPassword: {
        en: "Forgot Password",
        tr: "Şifremi Unuttum"
    },
    instanceFlagForgotPasswordText: {
        en: "Shows the password reset flow on the login screen and lets accounts request a reset link by email.",
        tr: "Giriş ekranında şifre sıfırlama akışını gösterir ve hesapların email ile sıfırlama bağlantısı istemesine izin verir."
    },
    instanceFlagSignInWithEmailCode: {
        en: "Sign in with Email Code",
        tr: "Email Kodu ile Giriş"
    },
    instanceFlagSignInWithEmailCodeText: {
        en: "Lets accounts sign in with a single use code sent to their email address instead of typing a password.",
        tr: "Hesapların şifre girmek yerine email adreslerine gönderilen tek kullanımlık kod ile giriş yapmasına izin verir."
    },
    instanceFlagSignInWithGoogle: {
        en: "Sign in with Google",
        tr: "Google ile Giriş"
    },
    instanceFlagSignInWithGoogleText: {
        en: "Shows the Google button on the login and register screens. This instance needs Google OAuth credentials configured for it to work.",
        tr: "Giriş ve kayıt ekranlarında Google butonunu gösterir. Çalışması için bu instance üzerinde Google OAuth bilgilerinin tanımlı olması gerekir."
    },
    instanceFlagSignInWithApple: {
        en: "Sign in with Apple",
        tr: "Apple ile Giriş"
    },
    instanceFlagSignInWithAppleText: {
        en: "Shows the Apple button on the login screen. This instance needs Apple sign in credentials configured for it to work.",
        tr: "Giriş ekranında Apple butonunu gösterir. Çalışması için bu instance üzerinde Apple ile giriş bilgilerinin tanımlı olması gerekir."
    },
    instanceFlagWorkspaceInit: {
        en: "Workspace Creation",
        tr: "Çalışma Alanı Oluşturma"
    },
    instanceFlagWorkspaceInitText: {
        en: "Lets members create new workspaces. Turn this off to keep a single workspace on this instance and let people join it by invitation.",
        tr: "Üyelerin yeni çalışma alanı oluşturmasına izin verir. Bu instance üzerinde tek bir çalışma alanı tutmak ve kişilerin davet ile katılmasını sağlamak için bunu kapatın."
    },
    instanceFlagAttachGoogleCalendar: {
        en: "Google Calendar Integration",
        tr: "Google Takvim Entegrasyonu"
    },
    instanceFlagAttachGoogleCalendarText: {
        en: "Lets members connect a Google Calendar and see its events inside Jinear. Calendars that are already connected keep syncing when this is turned off.",
        tr: "Üyelerin Google Takvim bağlamasına ve etkinliklerini Jinear içinde görmesine izin verir. Bu kapatıldığında halihazırda bağlı olan takvimler eşleşmeye devam eder."
    },
    instanceFlagMcpServer: {
        en: "AI Assistant Connections",
        tr: "Yapay Zeka Asistanı Bağlantıları"
    },
    instanceFlagMcpServerText: {
        en: "Lets members connect an AI assistant such as Claude or ChatGPT to this instance. The server must also be turned on in the instance configuration. Assistants that are already connected keep working when this is turned off, until a member disconnects them.",
        tr: "Üyelerin bu sunucuya Claude veya ChatGPT gibi bir yapay zeka asistanı bağlamasına izin verir. Sunucunun yapılandırmada da açık olması gerekir. Bu kapatıldığında halihazırda bağlı olan asistanlar, bir üye bağlantıyı kesene kadar çalışmaya devam eder."
    },
    instanceSettingsSideMenuWorkspaces: {
        en: "Workspaces",
        tr: "Çalışma Alanları"
    },
    instanceSettingsSideMenuTeams: {
        en: "Teams",
        tr: "Takımlar"
    },
    instanceSettingsSideMenuAccounts: {
        en: "Accounts",
        tr: "Hesaplar"
    },
    adminWorkspacesTitle: {
        en: "Workspaces",
        tr: "Çalışma Alanları"
    },
    adminTeamsTitle: {
        en: "Teams",
        tr: "Takımlar"
    },
    adminAccountsTitle: {
        en: "Accounts",
        tr: "Hesaplar"
    },
    adminWorkspacesCreateButtonLabel: {
        en: "Create Workspace",
        tr: "Çalışma Alanı Oluştur"
    },
    adminWorkspacesEmptyLabel: {
        en: "No workspaces found on this instance.",
        tr: "Bu instance üzerinde çalışma alanı bulunamadı."
    },
    adminWorkspaceRowRename: {
        en: "Rename",
        tr: "Yeniden Adlandır"
    },
    adminWorkspaceRowTier: {
        en: "Update Tier",
        tr: "Paketi Güncelle"
    },
    adminWorkspaceRowTeams: {
        en: "Teams",
        tr: "Takımlar"
    },
    adminWorkspaceRowMembers: {
        en: "Members",
        tr: "Üyeler"
    },
    adminWorkspaceRowDelete: {
        en: "Delete",
        tr: "Sil"
    },
    adminWorkspaceTier_BASIC: {
        en: "Basic",
        tr: "Basic"
    },
    adminWorkspaceTier_PRO: {
        en: "Pro",
        tr: "Pro"
    },
    adminWorkspaceRenameModalTitle: {
        en: "Rename Workspace",
        tr: "Çalışma Alanını Yeniden Adlandır"
    },
    adminWorkspaceRenameModalInfoText: {
        en: "Enter a new title for this workspace.",
        tr: "Bu çalışma alanı için yeni bir başlık girin."
    },
    adminWorkspaceTierModalTitle: {
        en: "Update Workspace Tier",
        tr: "Çalışma Alanı Paketini Güncelle"
    },
    adminWorkspaceDeleteDialogTitle: {
        en: "Delete Workspace",
        tr: "Çalışma Alanını Sil"
    },
    adminWorkspaceDeleteDialogContent: {
        en: "Are you sure you want to delete this workspace? This cannot be undone.",
        tr: "Bu çalışma alanını silmek istediğinize emin misiniz? Bu işlem geri alınamaz."
    },
    adminWorkspaceDeleteDialogConfirmLabel: {
        en: "Delete",
        tr: "Sil"
    },
    adminNewWorkspaceModalTitle: {
        en: "New Workspace",
        tr: "Yeni Çalışma Alanı"
    },
    adminNewWorkspaceFormTitleLabel: {
        en: "Title",
        tr: "Başlık"
    },
    adminNewWorkspaceFormHandleLabel: {
        en: "Handle",
        tr: "Kısa Ad"
    },
    adminNewWorkspaceFormOwnerLabel: {
        en: "Owner",
        tr: "Sahip"
    },
    adminNewWorkspaceFormPickOwnerLabel: {
        en: "Pick an account",
        tr: "Hesap seçin"
    },
    adminNewWorkspaceFormSubmitLabel: {
        en: "Create",
        tr: "Oluştur"
    },
    adminWorkspaceCreatedToast: {
        en: "Workspace created.",
        tr: "Çalışma alanı oluşturuldu."
    },
    adminWorkspaceMembersModalTitle: {
        en: "Workspace Members",
        tr: "Çalışma Alanı Üyeleri"
    },
    adminTeamMembersModalTitle: {
        en: "Team Members",
        tr: "Takım Üyeleri"
    },
    adminMembersModalEmptyLabel: {
        en: "No members found.",
        tr: "Üye bulunamadı."
    },
    adminMembersModalAddSectionTitle: {
        en: "Add Member",
        tr: "Üye Ekle"
    },
    adminMembersModalPickAccountLabel: {
        en: "Pick an account",
        tr: "Hesap seçin"
    },
    adminMembersModalAddButtonLabel: {
        en: "Add",
        tr: "Ekle"
    },
    adminMembersModalRemoveButtonLabel: {
        en: "Remove",
        tr: "Çıkar"
    },
    adminMemberRemoveDialogTitle: {
        en: "Remove Member",
        tr: "Üyeyi Çıkar"
    },
    adminMemberRemoveDialogContent: {
        en: "Are you sure you want to remove this member?",
        tr: "Bu üyeyi çıkarmak istediğinize emin misiniz?"
    },
    adminMemberRemoveDialogConfirmLabel: {
        en: "Remove",
        tr: "Çıkar"
    },
    adminMemberAddedToast: {
        en: "Member added.",
        tr: "Üye eklendi."
    },
    adminMemberRemovedToast: {
        en: "Member removed.",
        tr: "Üye çıkarıldı."
    },
    adminTeamsCreateButtonLabel: {
        en: "Create Team",
        tr: "Takım Oluştur"
    },
    adminTeamsGroupTitleSuffix: {
        en: "Teams",
        tr: "Takımları"
    },
    adminTeamsGroupEmptyLabel: {
        en: "No teams in this workspace.",
        tr: "Bu çalışma alanında takım yok."
    },
    adminTeamRowRename: {
        en: "Rename",
        tr: "Yeniden Adlandır"
    },
    adminTeamRowMembers: {
        en: "Members",
        tr: "Üyeler"
    },
    adminTeamRowDelete: {
        en: "Delete",
        tr: "Sil"
    },
    adminTeamRenameModalTitle: {
        en: "Rename Team",
        tr: "Takımı Yeniden Adlandır"
    },
    adminTeamRenameModalInfoText: {
        en: "Enter a new name for this team.",
        tr: "Bu takım için yeni bir isim girin."
    },
    adminTeamDeleteDialogTitle: {
        en: "Delete Team",
        tr: "Takımı Sil"
    },
    adminTeamDeleteDialogContent: {
        en: "Are you sure you want to delete this team? This cannot be undone.",
        tr: "Bu takımı silmek istediğinize emin misiniz? Bu işlem geri alınamaz."
    },
    adminTeamDeleteDialogConfirmLabel: {
        en: "Delete",
        tr: "Sil"
    },
    adminNewTeamModalTitle: {
        en: "New Team",
        tr: "Yeni Takım"
    },
    adminNewTeamFormWorkspaceLabel: {
        en: "Workspace",
        tr: "Çalışma Alanı"
    },
    adminNewTeamFormPickWorkspaceLabel: {
        en: "Pick a workspace",
        tr: "Çalışma alanı seçin"
    },
    adminNewTeamFormNameLabel: {
        en: "Name",
        tr: "İsim"
    },
    adminNewTeamFormTagLabel: {
        en: "Tag",
        tr: "Etiket"
    },
    adminNewTeamFormSubmitLabel: {
        en: "Create",
        tr: "Oluştur"
    },
    adminTeamCreatedToast: {
        en: "Team created.",
        tr: "Takım oluşturuldu."
    },
    adminAccountsCreateButtonLabel: {
        en: "Create Account",
        tr: "Hesap Oluştur"
    },
    adminAccountsEmptyLabel: {
        en: "No accounts found.",
        tr: "Hesap bulunamadı."
    },
    adminAccountRowUpdatePassword: {
        en: "Update Password",
        tr: "Şifreyi Güncelle"
    },
    adminAccountRowChangeEmail: {
        en: "Change Email",
        tr: "Emaili Değiştir"
    },
    adminAccountRowWorkspaces: {
        en: "Workspaces",
        tr: "Çalışma Alanları"
    },
    adminAccountRowTeams: {
        en: "Teams",
        tr: "Takımlar"
    },
    adminAccountPasswordModalTitle: {
        en: "Update Password",
        tr: "Şifreyi Güncelle"
    },
    adminAccountPasswordModalInfoText: {
        en: "Enter a new password for this account. The account will be asked to change it on next sign in.",
        tr: "Bu hesap için yeni bir şifre girin. Hesaptan bir sonraki girişte şifresini değiştirmesi istenecek."
    },
    adminAccountPasswordUpdatedToast: {
        en: "Password updated.",
        tr: "Şifre güncellendi."
    },
    adminAccountEmailModalTitle: {
        en: "Change Email",
        tr: "Emaili Değiştir"
    },
    adminAccountEmailModalInfoText: {
        en: "Enter a new email for this account. If mail is set up on this instance, the account must confirm the new email at the next sign in. If another account uses this email, change the email of that account first.",
        tr: "Bu hesap için yeni bir email girin. Bu instance üzerinde mail ayarlıysa, hesap bir sonraki girişte yeni emaili doğrulamalı. Bu emaili başka bir hesap kullanıyorsa, önce o hesabın emailini değiştirin."
    },
    adminAccountEmailUpdatedToast: {
        en: "Email updated.",
        tr: "Email güncellendi."
    },
    adminAccountWorkspacesModalTitle: {
        en: "Workspace Memberships",
        tr: "Çalışma Alanı Üyelikleri"
    },
    adminAccountWorkspacesModalEmptyLabel: {
        en: "This account is not a member of any workspace.",
        tr: "Bu hesap herhangi bir çalışma alanının üyesi değil."
    },
    adminAccountTeamsModalTitle: {
        en: "Team Memberships",
        tr: "Takım Üyelikleri"
    },
    adminAccountTeamsModalEmptyLabel: {
        en: "This account is not a member of any team.",
        tr: "Bu hesap herhangi bir takımın üyesi değil."
    },
    adminNewAccountModalTitle: {
        en: "New Account",
        tr: "Yeni Hesap"
    },
    adminNewAccountFormEmailLabel: {
        en: "Email",
        tr: "Email"
    },
    adminNewAccountFormPasswordLabel: {
        en: "Password",
        tr: "Şifre"
    },
    adminNewAccountFormSubmitLabel: {
        en: "Create",
        tr: "Oluştur"
    },
    adminAccountCreatedToast: {
        en: "Account created.",
        tr: "Hesap oluşturuldu."
    },
    adminTableHeaderTitle: {
        en: "Title",
        tr: "Başlık"
    },
    adminTableHeaderHandle: {
        en: "Handle",
        tr: "Kısa Ad"
    },
    adminTableHeaderTier: {
        en: "Tier",
        tr: "Paket"
    },
    adminTableHeaderName: {
        en: "Name",
        tr: "İsim"
    },
    adminTableHeaderTag: {
        en: "Tag",
        tr: "Etiket"
    },
    adminTableHeaderEmail: {
        en: "Email",
        tr: "Email"
    },
    adminTableHeaderCreatedDate: {
        en: "Created",
        tr: "Oluşturulma"
    },
    adminTableHeaderActions: {
        en: "Actions",
        tr: "İşlemler"
    },
    adminTableHeaderRole: {
        en: "Role",
        tr: "Rol"
    },
    adminTableHeaderWorkspace: {
        en: "Workspace",
        tr: "Çalışma Alanı"
    },
    adminTableHeaderTool: {
        en: "Tool",
        tr: "Araç"
    },
    adminTableHeaderCalls: {
        en: "Calls",
        tr: "Çağrı"
    },
    adminTableHeaderErrors: {
        en: "Errors",
        tr: "Hata"
    },
    adminTableHeaderAverageDuration: {
        en: "Avg. duration",
        tr: "Ort. süre"
    },
    adminTableHeaderClientId: {
        en: "Client ID",
        tr: "İstemci Kimliği"
    },
    adminTableHeaderType: {
        en: "Type",
        tr: "Tür"
    },
    adminTableHeaderRegistered: {
        en: "Registered",
        tr: "Kayıt"
    },
    adminTableHeaderStatus: {
        en: "Status",
        tr: "Durum"
    },
    adminTableHeaderDuration: {
        en: "Duration",
        tr: "Süre"
    },
    adminTableHeaderTime: {
        en: "Time",
        tr: "Zaman"
    },
    adminAccountPickerModalTitle: {
        en: "Pick Account",
        tr: "Hesap Seç"
    },
    adminWorkspacePickerModalTitle: {
        en: "Pick Workspace",
        tr: "Çalışma Alanı Seç"
    },

    instanceSettingsSideMenuMcp: {
        en: "AI Assistants",
        tr: "Yapay Zeka Asistanları"
    },
    adminMcpTitle: {
        en: "AI Assistant Connections",
        tr: "Yapay Zeka Asistanı Bağlantıları"
    },
    adminMcpIntro: {
        en: "How much the MCP server is used on this instance, which client applications registered themselves, and the recent calls. Turn the server on or off under General.",
        tr: "Bu sunucuda MCP sunucusunun ne kadar kullanıldığı, hangi istemci uygulamalarının kaydolduğu ve son çağrılar. Sunucuyu Genel bölümünden açıp kapatabilirsiniz."
    },
    adminMcpStatTotalCalls: {
        en: "Tool calls",
        tr: "Araç çağrısı"
    },
    adminMcpStatErrorCalls: {
        en: "Failed calls",
        tr: "Başarısız çağrı"
    },
    adminMcpStatActiveConnections: {
        en: "Active connections",
        tr: "Etkin bağlantı"
    },
    adminMcpStatWindowDays: {
        en: "Days counted",
        tr: "Sayılan gün"
    },
    adminMcpTopToolsTitle: {
        en: "Most used tools",
        tr: "En çok kullanılan araçlar"
    },
    adminMcpTopToolsEmpty: {
        en: "No tool has been called yet.",
        tr: "Henüz hiçbir araç çağrılmadı."
    },
    adminMcpClientsTitle: {
        en: "Registered client applications",
        tr: "Kayıtlı istemci uygulamaları"
    },
    adminMcpClientsText: {
        en: "Revoking a client cuts every connection made through it, for every account on this instance.",
        tr: "Bir istemciyi iptal etmek, bu sunucudaki her hesap için o istemci üzerinden yapılan tüm bağlantıları keser."
    },
    adminMcpClientsEmpty: {
        en: "No client application has registered yet.",
        tr: "Henüz hiçbir istemci uygulaması kaydolmadı."
    },
    adminMcpClientRevokeButton: {
        en: "Revoke",
        tr: "İptal et"
    },
    adminMcpLogTitle: {
        en: "Recent calls",
        tr: "Son çağrılar"
    },
    adminMcpLogEmpty: {
        en: "There are no calls in the log.",
        tr: "Kayıtta hiç çağrı yok."
    },
    mcpConnectionsTitle: {
        en: "AI Assistants",
        tr: "Yapay Zeka Asistanları"
    },
    mcpConnectionsIntro: {
        en: "Connect Claude or ChatGPT to this Jinear instance. The assistant can then read and change your work through the permissions you allow, and you can disconnect it here at any time.",
        tr: "Claude veya ChatGPT uygulamasını bu Jinear sunucusuna bağlayın. Asistan, izin verdiğiniz yetkilerle işinizi okuyabilir ve değiştirebilir. Bağlantıyı istediğiniz zaman buradan kesebilirsiniz."
    },
    mcpConnectionsServerUrlLabel: {
        en: "Server address for your assistant",
        tr: "Asistanınız için sunucu adresi"
    },
    mcpConnectionsCopyLabel: {
        en: "Copy",
        tr: "Kopyala"
    },
    mcpConnectionsCopiedLabel: {
        en: "Copied",
        tr: "Kopyalandı"
    },
    mcpConnectionsCopyFailed: {
        en: "The address could not be copied. Select it and copy it by hand.",
        tr: "Adres kopyalanamadı. Adresi seçip elle kopyalayın."
    },
    mcpConnectionsClaudeStepsTitle: {
        en: "In Claude",
        tr: "Claude içinde"
    },
    mcpConnectionsClaudeStep1: {
        en: "Open Settings, then Connectors.",
        tr: "Ayarlar bölümünü, sonra Bağlayıcılar bölümünü açın."
    },
    mcpConnectionsClaudeStep2: {
        en: "Choose Add custom connector and paste the address above.",
        tr: "Özel bağlayıcı ekle seçeneğini seçin ve yukarıdaki adresi yapıştırın."
    },
    mcpConnectionsClaudeStep3: {
        en: "Sign in when Jinear asks, then allow the permissions you want to give.",
        tr: "Jinear sorduğunda giriş yapın, sonra vermek istediğiniz izinleri onaylayın."
    },
    mcpConnectionsChatgptStepsTitle: {
        en: "In ChatGPT",
        tr: "ChatGPT içinde"
    },
    mcpConnectionsChatgptStep1: {
        en: "Turn on Developer Mode in Settings.",
        tr: "Ayarlar bölümünden Geliştirici Modunu açın."
    },
    mcpConnectionsChatgptStep2: {
        en: "Add a connector and paste the address above.",
        tr: "Bir bağlayıcı ekleyin ve yukarıdaki adresi yapıştırın."
    },
    mcpConnectionsChatgptStep3: {
        en: "Sign in when Jinear asks, then allow the permissions you want to give.",
        tr: "Jinear sorduğunda giriş yapın, sonra vermek istediğiniz izinleri onaylayın."
    },
    mcpConnectionsPrivateNetworkNote: {
        en: "Claude and ChatGPT connect from their own servers, so this address must be reachable from the internet over HTTPS. If this instance runs on a private network, use Claude Desktop with the mcp-remote proxy instead.",
        tr: "Claude ve ChatGPT kendi sunucularından bağlanır, bu nedenle bu adrese internet üzerinden HTTPS ile erişilebilmelidir. Bu sunucu özel bir ağda çalışıyorsa bunun yerine Claude Desktop uygulamasını mcp-remote ara sunucusu ile kullanın."
    },
    mcpConnectionsDocsLink: {
        en: "Read the setup guide",
        tr: "Kurulum kılavuzunu okuyun"
    },
    mcpConnectionsListTitle: {
        en: "Connected assistants",
        tr: "Bağlı asistanlar"
    },
    mcpConnectionsListEmpty: {
        en: "You have not connected an assistant yet.",
        tr: "Henüz bir asistan bağlamadınız."
    },
    mcpConnectionsAddressColumn: {
        en: "Address",
        tr: "Adres"
    },
    mcpConnectionsNameColumn: {
        en: "Name",
        tr: "Ad"
    },
    mcpConnectionsLastUsedLabel: {
        en: "Last used",
        tr: "Son kullanım"
    },
    mcpConnectionsNeverUsedLabel: {
        en: "Not used yet",
        tr: "Henüz kullanılmadı"
    },
    mcpConnectionsDisconnectButton: {
        en: "Disconnect",
        tr: "Bağlantıyı kes"
    },
    mcpSettingsSectionText: {
        en: "Connect Claude or ChatGPT to Jinear.",
        tr: "Claude veya ChatGPT'yi Jinear'a bağlayın."
    },
    mcpSettingsButtonLabel: {
        en: "Manage assistants",
        tr: "Asistanları yönet"
    },
    oauthConsentTitle: {
        en: "Connect an AI assistant",
        tr: "Bir yapay zeka asistanı bağlayın"
    },
    oauthConsentSubtitle: {
        en: "This application is asking to use your Jinear account. It can only do what you allow below, and you can disconnect it at any time.",
        tr: "Bu uygulama Jinear hesabınızı kullanmak istiyor. Yalnızca aşağıda izin verdiğiniz işlemleri yapabilir ve bağlantıyı istediğiniz zaman kesebilirsiniz."
    },
    oauthConsentScopesTitle: {
        en: "It will be able to:",
        tr: "Şunları yapabilecek:"
    },
    oauthConsentScopeWorkspaceRead: {
        en: "Read your workspaces, teams and members",
        tr: "Çalışma alanlarınızı, takımlarınızı ve üyeleri görüntüleyebilir"
    },
    oauthConsentScopeTasksRead: {
        en: "Read your tasks, boards and comments",
        tr: "Görevlerinizi, panolarınızı ve yorumları görüntüleyebilir"
    },
    oauthConsentScopeTasksWrite: {
        en: "Create and update tasks, boards and comments",
        tr: "Görev, pano ve yorum oluşturabilir ve güncelleyebilir"
    },
    oauthConsentScopeCalendarRead: {
        en: "Read your calendar events",
        tr: "Takvim etkinliklerinizi görüntüleyebilir"
    },
    oauthConsentScopeNotesRead: {
        en: "Read your notebooks and notes",
        tr: "Not defterlerinizi ve notlarınızı görüntüleyebilir"
    },
    oauthConsentScopeNotesWrite: {
        en: "Create, edit, move and delete your notes",
        tr: "Notlarınızı oluşturabilir, düzenleyebilir, taşıyabilir ve silebilir"
    },
    oauthConsentScopeFilesRead: {
        en: "Read your files, get links to them and see who can reach them",
        tr: "Dosyalarınızı görüntüleyebilir, bağlantılarını alabilir ve kimlerin erişebildiğini görebilir"
    },
    oauthConsentScopeFilesWrite: {
        en: "Upload, rename, move and delete your files, and change who can reach them",
        tr: "Dosyalarınızı yükleyebilir, yeniden adlandırabilir, taşıyabilir, silebilir ve kimlerin erişebileceğini değiştirebilir"
    },
    oauthConsentScopeOfflineAccess: {
        en: "Stay connected until you disconnect it",
        tr: "Siz bağlantıyı kesene kadar bağlı kalabilir"
    },
    oauthConsentLoopbackNote: {
        en: "This application runs on your own computer.",
        tr: "Bu uygulama kendi bilgisayarınızda çalışıyor."
    },
    oauthConsentRedirectNote: {
        en: "After you allow this, you go back to:",
        tr: "İzin verdikten sonra şu adrese dönersiniz:"
    },
    oauthConsentClientSiteLink: {
        en: "Application website",
        tr: "Uygulama web sitesi"
    },
    oauthConsentPrivacyLink: {
        en: "Privacy policy",
        tr: "Gizlilik politikası"
    },
    oauthConsentTermsLink: {
        en: "Terms of service",
        tr: "Kullanım koşulları"
    },
    oauthConsentAllowButton: {
        en: "Allow",
        tr: "İzin ver"
    },
    oauthConsentDenyButton: {
        en: "Deny",
        tr: "Reddet"
    },
    oauthConsentSignInFirst: {
        en: "Sign in to answer this request. You come straight back here afterwards.",
        tr: "Bu isteği yanıtlamak için giriş yapın. Sonrasında doğrudan buraya dönersiniz."
    },
    oauthConsentUnavailableTitle: {
        en: "This connection request is not available",
        tr: "Bu bağlantı isteği kullanılamıyor"
    },
    oauthConsentUnavailableText: {
        en: "It expired, it was already answered, or the link is incomplete. Start the connection again from your application.",
        tr: "Süresi doldu, zaten yanıtlandı veya bağlantı eksik. Bağlantıyı uygulamanızdan yeniden başlatın."
    },
    themePickerTabThemes: {
        en: "Themes",
        tr: "Temalar"
    },
    themePickerTabOptions: {
        en: "Font & cursor",
        tr: "Yazı tipi ve imleç"
    },
    themePickerSearchPlaceholder: {
        en: "Search themes",
        tr: "Tema ara"
    },
    themePickerEmptyState: {
        en: "No theme matches your search.",
        tr: "Aramanızla eşleşen tema yok."
    },
    themePickerFilterAll: {
        en: "All",
        tr: "Tümü"
    },
    themePickerFilterLight: {
        en: "Light",
        tr: "Açık"
    },
    themePickerFilterDark: {
        en: "Dark",
        tr: "Koyu"
    },
    themePickerOriginJinear: {
        en: "Jinear",
        tr: "Jinear"
    },
    themePickerOriginVscode: {
        en: "VS Code",
        tr: "VS Code"
    },
    themePickerOriginJetbrains: {
        en: "JetBrains",
        tr: "JetBrains"
    },
    themePickerOriginPopular: {
        en: "Popular",
        tr: "Popüler"
    },
    themePickerKeyboardHint: {
        en: "Use the arrow keys to preview, Enter to apply and Esc to close.",
        tr: "Önizlemek için ok tuşlarını, uygulamak için Enter, kapatmak için Esc tuşunu kullanın."
    },
    themePickerFontLabel: {
        en: "Font",
        tr: "Yazı tipi"
    },
    themePickerCaretLabel: {
        en: "Text cursor",
        tr: "Metin imleci"
    },
    themePickerCaretAuto: {
        en: "Default",
        tr: "Varsayılan"
    },
    themePickerCaretBar: {
        en: "Bar",
        tr: "Çubuk"
    },
    themePickerCaretBlock: {
        en: "Block",
        tr: "Blok"
    },
    themePickerCaretUnderscore: {
        en: "Underscore",
        tr: "Alt çizgi"
    },
    themePickerCursorLabel: {
        en: "Mouse cursor",
        tr: "Fare imleci"
    },
    themePickerCursorSystem: {
        en: "System",
        tr: "Sistem"
    },
    themePickerCursorPati: {
        en: "Cat paw",
        tr: "Kedi patisi"
    },
    themePickerCursorDog: {
        en: "Dog paw",
        tr: "Köpek patisi"
    },
    themePickerCursorDuck: {
        en: "Duck",
        tr: "Ördek"
    },
    themePickerCursorWand: {
        en: "Magic wand",
        tr: "Sihirli değnek"
    },
    themePickerCursorPixel: {
        en: "Pixel",
        tr: "Piksel"
    },
    themePickerCursorMitten: {
        en: "Mitten",
        tr: "Eldiven"
    },
    themePickerCursorHoverHint: {
        en: "Hover a tile to try it",
        tr: "Denemek için bir kutunun üzerine gelin"
    },
    themePickerCursorUnavailableHint: {
        en: "This device has no mouse cursor",
        tr: "Bu cihazda fare imleci yok"
    },
    themePickerFontMonoTag: {
        en: "Mono",
        tr: "Mono"
    },
    themePickerPreviewLabel: {
        en: "Preview",
        tr: "Önizleme"
    },
    themePickerPreviewTitle: {
        en: "Ship the onboarding flow",
        tr: "Tanıtım akışını yayına al"
    },
    themePickerPreviewText: {
        en: "Review the pricing page copy with design before Friday",
        tr: "Fiyat sayfası metnini cumadan önce tasarımla birlikte gözden geçir"
    },
    themePickerOpenButtonTitle: {
        en: "Change theme",
        tr: "Temayı değiştir"
    },
    appearanceSettingsTitle: {
        en: "Appearance",
        tr: "Görünüm"
    },
    appearanceSettingsText: {
        en: "Choose a theme, a font and a text cursor. Your choice applies to this device.",
        tr: "Bir tema, yazı tipi ve metin imleci seçin. Seçiminiz bu cihazda geçerli olur."
    },
    appearanceSettingsButtonLabel: {
        en: "Change theme",
        tr: "Temayı değiştir"
    },

    taskContextMenuOpen: {
        en: "Open task",
        tr: "Görevi aç"
    },
    taskContextMenuOpenInNewTab: {
        en: "Open in new tab",
        tr: "Yeni sekmede aç"
    },
    taskContextMenuCopyLink: {
        en: "Copy link",
        tr: "Linki kopyala"
    },
    taskContextMenuStatus: {
        en: "Status",
        tr: "Durum"
    },
    taskContextMenuTopic: {
        en: "Topic",
        tr: "Konu"
    },
    taskContextMenuDates: {
        en: "Dates",
        tr: "Tarihler"
    },
    taskContextMenuAssignee: {
        en: "Assignee",
        tr: "Atanan kişi"
    },
    taskContextMenuCollaborators: {
        en: "Collaborators",
        tr: "Ortak çalışanlar"
    },
    taskContextMenuBoards: {
        en: "Boards",
        tr: "Panolar"
    },
    taskContextMenuNone: {
        en: "None",
        tr: "Yok"
    },
    whatsNewButtonLabel: {
        en: "What's new",
        tr: "Yenilikler"
    },
    textEditorInsertTaskLink: {
        en: "Link a task",
        tr: "Görev bağla"
    },
    noteTextWidthFull: {
        en: "Full width",
        tr: "Tam genişlik"
    },
    noteTextWidthPage: {
        en: "Page width",
        tr: "Sayfa genişliği"
    },
    noteRelatedTasksTitle: {
        en: "Tasks mentioned in this note",
        tr: "Bu notta bahsedilen görevler"
    },
    noteHistoryButtonTooltip: {
        en: "Version history",
        tr: "Sürüm geçmişi"
    },
    noteHistoryModalTitle: {
        en: "Version history",
        tr: "Sürüm geçmişi"
    },
    noteHistoryToday: {
        en: "Today",
        tr: "Bugün"
    },
    noteHistoryYesterday: {
        en: "Yesterday",
        tr: "Dün"
    },
    noteHistoryCurrentVersion: {
        en: "Current",
        tr: "Güncel"
    },
    noteHistoryIsCurrentVersion: {
        en: "This is the current version",
        tr: "Bu güncel sürüm"
    },
    noteHistoryLoadOlder: {
        en: "Load older",
        tr: "Eskileri yükle"
    },
    noteHistoryEmpty: {
        en: "No older versions yet. Versions are saved while you edit.",
        tr: "Henüz eski sürüm yok. Sürümler sen düzenledikçe kaydedilir."
    },
    noteHistoryEditedBy: {
        en: "Edited by ${username}, ${date}",
        tr: "${username} düzenledi, ${date}"
    },
    noteHistoryRestore: {
        en: "Restore",
        tr: "Geri yükle"
    },
    noteHistoryRestoreAreYouSureTitle: {
        en: "Restore this version?",
        tr: "Bu sürüm geri yüklensin mi?"
    },
    noteHistoryRestoreAreYouSureText: {
        en: "The note changes to this version for all members. You can undo this from the history.",
        tr: "Not tüm üyeler için bu sürüme döner. Bunu geçmişten geri alabilirsin."
    },
    noteHistoryRestoreAreYouSureConfirmLabel: {
        en: "Restore",
        tr: "Geri yükle"
    },
    workspaceSettingsPageCustomFieldsTab: {
        en: "Custom fields",
        tr: "Özel alanlar"
    },
    workspaceCustomFieldsTabDescription: {
        en: "Fields for the tasks of all teams in this workspace. Tasks show them before the team fields.",
        tr: "Bu çalışma alanındaki tüm ekiplerin görevleri için alanlar. Görevler bu alanları ekip alanlarından önce gösterir."
    },
    workspaceCustomFieldsTabEmpty: {
        en: "This workspace has no custom fields.",
        tr: "Bu çalışma alanında özel alan yok."
    },
    workspaceCustomFieldsTabFieldCount: {
        en: "${count} of ${limit} workspace fields",
        tr: "Çalışma alanı alanları: ${count} / ${limit}"
    },
    taskCustomFieldType_TEXT: {
        en: "Text",
        tr: "Metin"
    },
    taskCustomFieldType_NUMBER: {
        en: "Number",
        tr: "Sayı"
    },
    taskCustomFieldType_SELECT: {
        en: "Select",
        tr: "Seçim"
    },
    taskCustomFieldType_MEMBER: {
        en: "Member",
        tr: "Üye"
    },
    taskCustomFieldType_DATE: {
        en: "Date",
        tr: "Tarih"
    },
    taskCustomFieldType_CHECKBOX: {
        en: "Checkbox",
        tr: "Onay kutusu"
    },
    taskCustomFieldDefinitionOptionCountOne: {
        en: "1 option",
        tr: "1 seçenek"
    },
    taskCustomFieldDefinitionOptionCountMany: {
        en: "${count} options",
        tr: "${count} seçenek"
    },
    taskCustomFieldDefinitionDecimalPlacesOne: {
        en: "1 decimal place",
        tr: "1 ondalık basamak"
    },
    taskCustomFieldDefinitionDecimalPlacesMany: {
        en: "${count} decimal places",
        tr: "${count} ondalık basamak"
    },
    taskCustomFieldDefinitionAllowsMultipleValues: {
        en: "Many values",
        tr: "Birden çok değer"
    },
    taskCustomFieldDefinitionRequired: {
        en: "Required",
        tr: "Zorunlu"
    },
    taskCustomFieldDefinitionShownOnTaskRow: {
        en: "On task rows and cards",
        tr: "Görev satırlarında ve kartlarında"
    },
    taskCustomFieldDefinitionDragTooltip: {
        en: "Drag to reorder",
        tr: "Sıralamak için sürükleyin"
    },
    taskCustomFieldDefinitionMoveUpTooltip: {
        en: "Move up",
        tr: "Yukarı taşı"
    },
    taskCustomFieldDefinitionMoveDownTooltip: {
        en: "Move down",
        tr: "Aşağı taşı"
    },
    workspaceCustomFieldsTabNewFieldButton: {
        en: "New field",
        tr: "Yeni alan"
    },
    taskCustomFieldDefinitionEditTooltip: {
        en: "Edit",
        tr: "Düzenle"
    },
    taskCustomFieldDefinitionDeleteTooltip: {
        en: "Delete",
        tr: "Sil"
    },
    taskCustomFieldRemoveAreYouSureTitle: {
        en: "Delete ${name}?",
        tr: "${name} silinsin mi?"
    },
    taskCustomFieldRemoveAreYouSureText: {
        en: "All tasks lose their values for this field. You cannot undo this.",
        tr: "Tüm görevler bu alandaki değerlerini kaybeder. Bunu geri alamazsın."
    },
    taskCustomFieldRemoveAreYouSureConfirmLabel: {
        en: "Delete",
        tr: "Sil"
    },
    taskCustomFieldEditorModalNewWorkspaceFieldTitle: {
        en: "New workspace field",
        tr: "Çalışma alanı için yeni alan"
    },
    taskCustomFieldEditorModalEditTitle: {
        en: "Edit field",
        tr: "Alanı düzenle"
    },
    taskCustomFieldEditorNameLabel: {
        en: "Name",
        tr: "Ad"
    },
    taskCustomFieldEditorChangeIconAndColorTooltip: {
        en: "Change icon and color",
        tr: "İkonu ve rengi değiştir"
    },
    taskCustomFieldEditorDescriptionLabel: {
        en: "Description",
        tr: "Açıklama"
    },
    taskCustomFieldEditorOptionalHint: {
        en: "Optional",
        tr: "İsteğe bağlı"
    },
    taskCustomFieldEditorTypeLabel: {
        en: "Type",
        tr: "Tür"
    },
    taskCustomFieldEditorTypeHint: {
        en: "You cannot change it later.",
        tr: "Sonra değiştiremezsin."
    },
    taskCustomFieldEditorTypeLockedHint: {
        en: "You cannot change the type of a field.",
        tr: "Bir alanın türünü değiştiremezsin."
    },
    taskCustomFieldTypeDetail_TEXT: {
        en: "Short text",
        tr: "Kısa metin"
    },
    taskCustomFieldTypeDetail_NUMBER: {
        en: "Points, hours",
        tr: "Puan, saat"
    },
    taskCustomFieldTypeDetail_SELECT: {
        en: "From a list",
        tr: "Listeden"
    },
    taskCustomFieldTypeDetail_MEMBER: {
        en: "Team members",
        tr: "Ekip üyeleri"
    },
    taskCustomFieldTypeDetail_DATE: {
        en: "A day",
        tr: "Bir gün"
    },
    taskCustomFieldTypeDetail_CHECKBOX: {
        en: "Yes or no",
        tr: "Evet ya da hayır"
    },
    taskCustomFieldEditorOptionsLabel: {
        en: "Options",
        tr: "Seçenekler"
    },
    taskCustomFieldEditorOptionsSaveAtOnceHint: {
        en: "Option changes save at once.",
        tr: "Seçenek değişiklikleri hemen kaydedilir."
    },
    taskCustomFieldEditorDecimalPlacesLabel: {
        en: "Decimal places",
        tr: "Ondalık basamak"
    },
    taskCustomFieldEditorAllowMultipleValuesLabel: {
        en: "Allow many values",
        tr: "Birden çok değere izin ver"
    },
    taskCustomFieldEditorAllowMultipleOptionsDetail: {
        en: "A task can have more than one option. You cannot change it later.",
        tr: "Bir görev birden çok seçenek alabilir. Sonra değiştiremezsin."
    },
    taskCustomFieldEditorAllowMultipleMembersDetail: {
        en: "A task can have more than one member. You cannot change it later.",
        tr: "Bir görev birden çok üye alabilir. Sonra değiştiremezsin."
    },
    taskCustomFieldEditorAllowsMultipleValuesLocked: {
        en: "A task can have many values. You cannot change this.",
        tr: "Bir görev birden çok değer alabilir. Bu değiştirilemez."
    },
    taskCustomFieldEditorAllowsSingleValueLocked: {
        en: "A task can have one value. You cannot change this.",
        tr: "Bir görev tek değer alabilir. Bu değiştirilemez."
    },
    taskCustomFieldEditorMembersCanAddOptionsLabel: {
        en: "Members can add options",
        tr: "Üyeler seçenek ekleyebilir"
    },
    taskCustomFieldEditorMembersCanAddOptionsDetail: {
        en: "Members create a new option from the picker in a task.",
        tr: "Üyeler bir görevdeki seçiciden yeni seçenek oluşturabilir."
    },
    taskCustomFieldEditorNoTypeSettings: {
        en: "This type has no more settings.",
        tr: "Bu türün başka ayarı yok."
    },
    taskCustomFieldEditorRequiredLabel: {
        en: "Required",
        tr: "Zorunlu"
    },
    taskCustomFieldEditorRequiredDetail: {
        en: "A new task must have a value.",
        tr: "Yeni bir görevin bu alanda değeri olmalı."
    },
    taskCustomFieldEditorShowOnTaskRowLabel: {
        en: "Show on task rows and cards",
        tr: "Görev satırlarında ve kartlarında göster"
    },
    taskCustomFieldEditorShowOnTaskRowDetail: {
        en: "The value shows in task lists and on board cards.",
        tr: "Değer görev listelerinde ve pano kartlarında görünür."
    },
    taskCustomFieldEditorCancelButton: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    taskCustomFieldEditorSaveButton: {
        en: "Save",
        tr: "Kaydet"
    },
    taskCustomFieldEditorCreateButton: {
        en: "Create field",
        tr: "Alanı oluştur"
    },
    taskCustomFieldOptionDragTooltip: {
        en: "Drag to reorder",
        tr: "Sıralamak için sürükleyin"
    },
    taskCustomFieldOptionColorLabel: {
        en: "Option color",
        tr: "Seçenek rengi"
    },
    taskCustomFieldOptionLabelLabel: {
        en: "Option label",
        tr: "Seçenek etiketi"
    },
    taskCustomFieldOptionRemoveTooltip: {
        en: "Remove option",
        tr: "Seçeneği kaldır"
    },
    taskCustomFieldOptionNewOptionPlaceholder: {
        en: "New option",
        tr: "Yeni seçenek"
    },
    taskCustomFieldOptionAddButton: {
        en: "Add",
        tr: "Ekle"
    },
    taskCustomFieldOptionLabelTaken: {
        en: "An option with the label \"${label}\" already exists.",
        tr: "\"${label}\" etiketli bir seçenek zaten var."
    },
    taskCustomFieldOptionLimitReached: {
        en: "A field can have up to ${limit} options.",
        tr: "Bir alanın en fazla ${limit} seçeneği olabilir."
    },
    taskCustomFieldOptionRemoveAreYouSureTitle: {
        en: "Remove this option?",
        tr: "Bu seçenek kaldırılsın mı?"
    },
    taskCustomFieldOptionRemoveAreYouSureText: {
        en: "Tasks keep this value, and it shows as deleted. You cannot pick it again.",
        tr: "Görevler bu değeri korur ve değer silinmiş olarak görünür. Bu seçeneği bir daha seçemezsin."
    },
    taskCustomFieldOptionRemoveAreYouSureConfirmLabel: {
        en: "Remove",
        tr: "Kaldır"
    },
    taskCustomFieldEditorModalNewTeamFieldTitle: {
        en: "New field for ${teamName}",
        tr: "${teamName} için yeni alan"
    },
    teamSettingsPageGeneralTab: {
        en: "General",
        tr: "Genel"
    },
    teamSettingsPageWorkflowTab: {
        en: "Workflow",
        tr: "İş Akışı"
    },
    teamSettingsPageCustomFieldsTab: {
        en: "Custom fields",
        tr: "Özel alanlar"
    },
    teamSettingsPageTopicsTab: {
        en: "Topics",
        tr: "Konular"
    },
    teamTopicSettingsDescription: {
        en: "Topics are labels that group the tasks of this team.",
        tr: "Konular, bu takımın görevlerini gruplayan etiketlerdir."
    },
    teamTopicSettingsEmpty: {
        en: "This team has no topics yet.",
        tr: "Bu takımın henüz konusu yok."
    },
    teamTopicSettingsNewTopicButton: {
        en: "New topic",
        tr: "Yeni konu"
    },
    teamTopicRowShowTasksTooltip: {
        en: "Show tasks",
        tr: "Görevleri göster"
    },
    teamTopicRowEditTooltip: {
        en: "Edit topic",
        tr: "Konuyu düzenle"
    },
    topicScreenBackToTopicsButton: {
        en: "Topics",
        tr: "Konular"
    },
    teamCustomFieldSettingsDescription: {
        en: "Extra fields for the tasks of this team. Tasks show the workspace fields first.",
        tr: "Bu ekibin görevleri için ek alanlar. Görevler önce çalışma alanı alanlarını gösterir."
    },
    teamCustomFieldSettingsWorkspaceFieldsGroupLabel: {
        en: "From workspace",
        tr: "Çalışma alanından"
    },
    teamCustomFieldSettingsWorkspaceFieldsGroupHint: {
        en: "Edit them in workspace settings",
        tr: "Çalışma alanı ayarlarında düzenle"
    },
    teamCustomFieldSettingsWorkspaceFieldsGroupReadOnlyHint: {
        en: "Workspace admins edit these fields.",
        tr: "Bu alanları çalışma alanı yöneticileri düzenler."
    },
    teamCustomFieldSettingsWorkspaceFieldsEmpty: {
        en: "No workspace fields yet. Workspace fields show on the tasks of every team.",
        tr: "Henüz çalışma alanı alanı yok. Çalışma alanı alanları her ekibin görevlerinde görünür."
    },
    teamCustomFieldSettingsWorkspaceFieldsEmptyLink: {
        en: "Add them in workspace settings",
        tr: "Çalışma alanı ayarlarından ekle"
    },
    teamCustomFieldSettingsTeamOwnFieldsGroupLabel: {
        en: "This team",
        tr: "Bu ekip"
    },
    teamCustomFieldSettingsTeamOwnFieldsEmpty: {
        en: "This team has no custom fields of its own.",
        tr: "Bu ekibin kendi özel alanı yok."
    },
    teamCustomFieldSettingsNewFieldButton: {
        en: "New field",
        tr: "Yeni alan"
    },
    teamCustomFieldSettingsFieldCount: {
        en: "${count} of ${limit} team fields",
        tr: "Ekip alanları: ${count} / ${limit}"
    },
    taskCustomFieldsSectionTitle: {
        en: "Fields",
        tr: "Alanlar"
    },
    taskCustomFieldsSectionManageButton: {
        en: "Manage",
        tr: "Yönet"
    },
    taskCustomFieldValueEmpty: {
        en: "Empty",
        tr: "Boş"
    },
    taskCustomFieldValueOptionDeleted: {
        en: "Option deleted",
        tr: "Seçenek silindi"
    },
    taskCustomFieldValueChecked: {
        en: "Yes",
        tr: "Evet"
    },
    taskCustomFieldValueUnchecked: {
        en: "No",
        tr: "Hayır"
    },
    taskCustomFieldValueRequiredCannotBeEmpty: {
        en: "This field is required, so it cannot be empty.",
        tr: "Bu alan zorunlu, boş bırakılamaz."
    },
    taskCustomFieldValueNotANumber: {
        en: "Write a number, for example 12.5.",
        tr: "Bir sayı yaz, örneğin 12,5."
    },
    taskCustomFieldValueWholeNumberOnly: {
        en: "Write a whole number.",
        tr: "Tam sayı yaz."
    },
    taskCustomFieldValueTooManyDecimalPlaces: {
        en: "Use up to ${count} decimal places.",
        tr: "En fazla ${count} ondalık basamak kullan."
    },
    taskCustomFieldValueTooManyDigits: {
        en: "Use up to ${count} digits.",
        tr: "En fazla ${count} basamak kullan."
    },
    newTaskFormRequiredCustomFieldsMissing: {
        en: "Fill in the required fields: ${fieldNames}",
        tr: "Zorunlu alanları doldur: ${fieldNames}"
    },
    taskCustomFieldOptionPickerSearchPlaceholder: {
        en: "Search options",
        tr: "Seçeneklerde ara"
    },
    taskCustomFieldOptionPickerSearchOrCreatePlaceholder: {
        en: "Search or create an option",
        tr: "Seçenek ara veya oluştur"
    },
    taskCustomFieldOptionPickerNoValue: {
        en: "No value",
        tr: "Değer yok"
    },
    taskCustomFieldOptionPickerCreateOption: {
        en: "Create \"${label}\"",
        tr: "\"${label}\" oluştur"
    },
    taskCustomFieldOptionPickerFieldHasNoOptions: {
        en: "This field has no options yet.",
        tr: "Bu alanda henüz seçenek yok."
    },
    taskCustomFieldOptionPickerNoOptionMatches: {
        en: "No option matches your search.",
        tr: "Aramana uyan seçenek yok."
    },
    taskCustomFieldOptionPickerPickedCount: {
        en: "${count} selected",
        tr: "${count} seçili"
    },
    taskCustomFieldOptionPickerCancelButton: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    taskCustomFieldOptionPickerDoneButton: {
        en: "Done",
        tr: "Tamam"
    },
    refreshButtonLabel: {
        en: "Refresh",
        tr: "Yenile"
    },
    refreshButtonOfflineMessage: {
        en: "You're offline. The data on this page may be out of date.",
        tr: "Çevrimdışısınız. Bu sayfadaki veriler güncel olmayabilir."
    },
    iconAndColorPickerModalTitle: {
        en: "Icon and color",
        tr: "İkon ve renk"
    },
    iconAndColorPickerSearchPlaceholder: {
        en: "Search icons",
        tr: "İkon ara"
    },
    iconAndColorPickerDefaultIconTooltip: {
        en: "Default icon",
        tr: "Varsayılan ikon"
    },
    iconAndColorPickerNoIconMatches: {
        en: "No icon matches your search.",
        tr: "Aramana uyan ikon yok."
    },
    iconAndColorPickerDefaultColorTooltip: {
        en: "Default color",
        tr: "Varsayılan renk"
    },
    iconAndColorPickerCustomColorTooltip: {
        en: "Custom color",
        tr: "Özel renk"
    },
    iconAndColorPickerCancelButton: {
        en: "Cancel",
        tr: "Vazgeç"
    },
    iconAndColorPickerDoneButton: {
        en: "Done",
        tr: "Tamam"
    },
    workflowStatusChangeIconAndColorTooltip: {
        en: "Change icon and color",
        tr: "İkonu ve rengi değiştir"
    },
    sessionEndedToast: {
        en: "Your session has ended. Log in again.",
        tr: "Oturumunuz sona erdi. Tekrar giriş yapın."
    },
    viaClientLabel: {
        en: "via ${clientName}",
        tr: "${clientName} aracılığıyla"
    },
    accountSessionsTitle: {
        en: "Sessions",
        tr: "Oturumlar"
    },
    accountSessionsSectionText: {
        en: "See where you are logged in, and end the sessions you do not recognize.",
        tr: "Nerelerde giriş yaptığınızı görün ve tanımadığınız oturumları sonlandırın."
    },
    accountSessionsButtonLabel: {
        en: "Manage sessions",
        tr: "Oturumları yönet"
    },
    accountSessionsBrowserListTitle: {
        en: "Browser sessions",
        tr: "Tarayıcı oturumları"
    },
    accountSessionsDeviceColumn: {
        en: "Device",
        tr: "Cihaz"
    },
    accountSessionsIpAddressColumn: {
        en: "IP address",
        tr: "IP adresi"
    },
    accountSessionsLoggedInColumn: {
        en: "Logged in",
        tr: "Giriş"
    },
    accountSessionsLastActiveColumn: {
        en: "Last active",
        tr: "Son etkinlik"
    },
    accountSessionUnknownDevice: {
        en: "Unknown device",
        tr: "Bilinmeyen cihaz"
    },
    accountSessionThisDevice: {
        en: "This device",
        tr: "Bu cihaz"
    },
    accountSessionLoginMethodPassword: {
        en: "Password",
        tr: "Parola"
    },
    accountSessionLoginMethodEmailCode: {
        en: "Email code",
        tr: "E-posta kodu"
    },
    accountSessionLastActiveUnknown: {
        en: "Unknown",
        tr: "Bilinmiyor"
    },
    accountSessionEndButton: {
        en: "End",
        tr: "Sonlandır"
    },
    accountSessionsEndOthersButton: {
        en: "End all other sessions",
        tr: "Diğer tüm oturumları sonlandır"
    },
    accountSessionsEndOthersAreYouSureTitle: {
        en: "End all other sessions?",
        tr: "Diğer tüm oturumlar sonlandırılsın mı?"
    },
    accountSessionsEndOthersAreYouSureText: {
        en: "All other browsers and devices are logged out. You stay logged in here, and connected assistants stay connected.",
        tr: "Diğer tüm tarayıcı ve cihazlarda oturumunuz kapatılır. Burada girişiniz açık kalır, bağlı asistanların bağlantısı kesilmez."
    },
    mentionPickerNoAccess: {
        en: "Has no access",
        tr: "Erişimi yok"
    },
    tourModalStepCount: {
        en: "${step} of ${total}",
        tr: "${step} / ${total}"
    },
    tourModalSkipButton: {
        en: "Skip tour",
        tr: "Turu geç"
    },
    tourModalBackButton: {
        en: "Back",
        tr: "Geri"
    },
    tourModalNextButton: {
        en: "Next",
        tr: "İleri"
    },
    tourModalFinishButton: {
        en: "Start using Jinear",
        tr: "Jinear'ı kullanmaya başla"
    },
    tourSectionTitle: {
        en: "Jinear tour",
        tr: "Jinear turu"
    },
    tourSectionText: {
        en: "See how workspaces, teams, tasks, boards and notes work together.",
        tr: "Çalışma alanlarının, ekiplerin, görevlerin, panoların ve notların birlikte nasıl çalıştığını görün."
    },
    tourSectionButtonLabel: {
        en: "Open the tour",
        tr: "Turu aç"
    },
    tourLoadFailedToast: {
        en: "The tour could not be loaded. Please try again later.",
        tr: "Tur yüklenemedi. Lütfen daha sonra tekrar deneyin."
    },
    tourOfferCardTitle: {
        en: "New to Jinear?",
        tr: "Jinear'da yeni misiniz?"
    },
    tourOfferCardText: {
        en: "Short videos show how teams, tasks, boards and notes work together.",
        tr: "Kısa videolar ekiplerin, görevlerin, panoların ve notların birlikte nasıl çalıştığını gösterir."
    },
    tourOfferCardOpenButton: {
        en: "Watch the tour",
        tr: "Turu izle"
    },
    tourOfferCardDismissButton: {
        en: "Close",
        tr: "Kapat"
    },
    tourOfferCardDismissedToast: {
        en: "You can open the tour from your profile at any time.",
        tr: "Turu istediğiniz zaman profilinizden açabilirsiniz."
    },

};

export default translations;