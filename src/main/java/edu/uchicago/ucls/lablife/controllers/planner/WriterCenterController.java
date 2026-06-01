package edu.uchicago.ucls.lablife.controllers.planner;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;

import java.awt.Desktop;
import java.net.URI;
import java.net.URL;
import java.util.ResourceBundle;

public class WriterCenterController implements Initializable {

    private static final String APPOINTMENT_URL =
            "https://calendar.google.com/calendar/u/0/appointments/schedules/AcZssZ2Z2F8KvDB6sPyowIAolFytEyQrOQSvgGV5ph0Fr8W-6fUzPbir5HA9poptDYwnK28WJLfZkusF";

    @FXML private Label lblBody;

    private Runnable onBack;

    public void setOnBack(Runnable callback) {
        this.onBack = callback;
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        lblBody.setText("""
                The U-High Writer's Center supports Lab's mission to promote in all students "an enduring spirit of scholarship, curiosity, creativity, and confidence." The Writer's Center is guided by a philosophy that understands writing as a process rather than a means to an end. Therefore, instead of "fixing" student writing or working toward a specific grade or outcome, the Writer's Center invites students to think out loud, try new approaches, and evaluate and reflect on their writing - ultimately equipping students with skills and strategies that will serve their writing and thinking going forward. This student-centered approach means that students set the agenda for meetings and retain authority and authorship over their writing.

                The goals of the Writer's Center are to:

                support students in developing a positive relationship with writing that serves them throughout their academic, personal, and professional lives;

                encourage a reflective, recursive approach to writing;

                provide a comfortable, inviting, inclusive space in which to write; and

                develop and expand conversations about writing across departments and throughout the U-High community.

                To advance these goals, we offer free, individualized, one-on-one consultations to U-High students of all grades, backgrounds, and abilities, at all stages of the writing process. We are available to help with writing for any purpose, from class assignments to independent creative writing projects to college admissions essays. In addition to writing consultations, students are invited to come to the Writer's Center to write independently at any time during the school day.

                How do I schedule an appointment?
                The Writer's Center is open during school hours. Students may book up to two appointments per week. Students can sign up on the Writer's Center scheduling calendar, or on the iPad outside the Writer's Center (Judd 307). In addition, the Writer's Center is open for drop-in appointments during all Lab periods.

                Who works in the Writer's Center?
                The Writer's Center is staffed by:

                Christine Himmelfarb, director of the Writer's Center, is an English teacher with 13 years of experience at the secondary level. She joined the U-High English department in 2013 and has taught at each level of U-High's English program. She has an MA in humanities from the University of Chicago and has worked as a journalist and copy editor.

                Rose Malloy, writing specialist, is available throughout the day in the Writer's Center. She joined the U-High community in 2025, following eight years of teaching introductory, advanced, and research writing courses at the University of Chicago. She has an MA in history from the University of Chicago, and prior experience in commercial and academic publishing.

                What happens during a Writer's Center appointment?
                If you are coming to the Writer's Center to discuss a specific piece of writing, feel free to share it ahead of the appointment by emailing or sharing a Google doc with writerscenter@ucls.uchicago.edu. You can also bring a paper copy to the appointment.

                At the beginning of the session, you may be asked to say a few words about your goals for the piece of writing you've brought, any strengths or weaknesses you perceive in the writing, and/or any concerns about the piece.

                Think of the appointment as a conversation, rather than a matter of telling you what you did wrong or seeking and finding errors in your writing.

                What kinds of writing can students bring to the Writer's Center?
                We will help with any type of writing. Students often bring in writing assignments from English, history, or science classes. We also help with writing for extracurricular activities, applications or essays for summer internships, fiction, poetry, and creative nonfiction essays. Students can also come with ideas that are not written down, to simply talk about writing. We can talk to you about writing projects at any stage of development: from brainstorming and creating a writing schedule to final drafts. We welcome reluctant writers who hope to change their relationship to writing.

                How can the Writer's Center help students with their college applications?
                Each year, in collaboration with U-High's college counselors and the English department, the Writer's Center hosts a College Essay Workshop for rising seniors. The workshop is usually held in late August, and students spend three days working on their college essays under the guidance of faculty. Information about the workshop is distributed to families in the spring of grade 11, and registration for this free program happens by the end of that academic year.

                In fall and winter, twelfth graders can make up to two appointments per week to brainstorm, draft, edit, and revise their Common App essay as well as supplemental pieces of writing for college admissions.
                """);
    }

    @FXML
    private void onMakeAppointment() {
        try {
            URI uri = new URI(APPOINTMENT_URL);
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(uri);
            } else {
                throw new UnsupportedOperationException("Desktop browsing is not supported.");
            }
        } catch (Exception ex) {
            Alert alert = new Alert(Alert.AlertType.ERROR, "Unable to open the appointment calendar.");
            alert.setHeaderText("Writer's Center");
            alert.showAndWait();
        }
    }

    @FXML
    private void onBack() {
        if (onBack != null) onBack.run();
    }
}
