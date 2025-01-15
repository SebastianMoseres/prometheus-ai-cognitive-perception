# Prometheus

This is the integrated REPO for the final Prometheus Simulator and AI.

![Prometheus high-level flowchart](docs/PrometheusFlowchart.jpg)

At present the project contains:
* AI Portions
  * Packages for NN, KNN, ES, and META
  * NN & KNN & META only have code stubs
  * Base Expert System Layer in <code>src/ExpertSystem</code>
  * Base common AI modules in <code>src/BasicAI</code>
* Simulator Portion
  * Base simulator code in src
  * <code>Main.main()</code> has the main program
  * <code>WorldView.update()</code> is the simulation loop
* Testers
  * <code>TesterExpertSystem.main()</code> has the tester for the expert system
  * Make similar testers for other packages.

## Responsibilities

The parts of the project assigned to you are your total responsibility. Of course the professor is still available to help in your parts.

Make sure to manage the repo correctly by Pulling before you do work and then pushing after you finish work.

* Joseph
  * Simulator
  * Expert System
  * Neural Network
* Shared
  * Class Prometheus
  * Repo structure and directory structure
  * Experiments
* Selina
  * Knowledge nodes
  * Meta modeller

## Development Goals

The development phase we are currently in is marked as (CURRENT).
The development phases that have completed are marked as (COMPLETED).

* Goal 1: Building well engineered software
  * Track development through commenting
    * <code>// TODO:</code> to indicate the code you are developing now. Please this comment at the location you are working.
    * <code>// TODO: Future - </code> to indicate the code you want to do in the future. Please this comment at the location you think the code should go.
    * The TODO comments generate warnings in IntelliJ when commit and push, but these can be ignored as just IDE notifications to you. It does not cause problems to ignore.
    * Make sure to write helpful comments for each function.
  * Modularize things through functions and classes, but don't overdo this to complication.
  * Use design-patterns when you can.
* Goal 2: Software development phases
  * Phase 0 (COMPLETED) - Base code
    * The initial code added to this repo.
  * Phase 1 (CURRENT) - Assembling the parts
    * Stub NN connected to sensors
    * Base KNN implemented
    * Base ES fully implemented
    * Create <code>Prometheus.think()</code> to house the full AI model.
    * Add additional sensor/motor functions in simulator
    * Phase 2 - Foundation testing
      * Test Phase 1 to our satisfaction
      * Fix what needs to be fixed
    * Phase 3 - META
      * Base META implemented
      * Test META to our satisfaction
      * Fix what needs to be fixed
    * Phase 4 - Decide on next steps.

## How to run Prometheus

* Step 1: Edit or create the simulator's configuration file.
  * <code>src/config.txt</code> is the base experimental configuration file.
* Step 2: Run <code>Main.main()</code>
  * It will prompt you for the configuration file.
  * Enter <code>src/config.txt</code>
* Step 3: If the configuration file loads correctly, you will see:
  * A graphic of the world with objects and robots
  * A display of information in the console
* Notes:
  * Each AI layer will have its own knowledge base file. At present only the ES file is implemented. 
  * A sample file can be found at <code>src/ExpertSystem/rulebase.txt</code> and <code>src/ExpertSystem/ruleBase2.txt</code>
  * We probably want a directory outside of the AI layers to store these knowledge bases.

## Prometheus Simulator vr 0.1

* Source Files:
<table>
  <tr><td>Main.java</td><td>Simulator setup and main loop</td></tr>
  <tr><td>ConfigFileReader.java</td><td>Extracts world information from configuration file</td></tr>
  <tr><td>WorldModel.java</td><td>Stores the world model</td></tr>
  <tr><td>WorldView.java</td><td>Displays GUI to user from the WorldModel</td></tr>
  <tr><td>WorldObject.java</td><td>An ArrayList of all the objects in the world</td></tr>
</table>

* Supporting Files:
<table>
  <tr><td>Config.txt</td><td>Sample configuration file (any filename can be used)</td></tr>
</table>

* Development Environment:
  * Intelli J
<br></br>
* Auxiliary Modules:
  * The Prometheus Full BasicAI.AI will be merged with the project

## How to use GitLab

To make it easy for you to get started with GitLab, here's a list of recommended next steps.

Already a pro? Just edit this README.md and make it your own. Want to make it easy? [Use the template at the bottom](#editing-this-readme)!

## Add your files

- [ ] [Create](https://docs.gitlab.com/ee/user/project/repository/web_editor.html#create-a-file) or [upload](https://docs.gitlab.com/ee/user/project/repository/web_editor.html#upload-a-file) files
- [ ] [Add files using the command line](https://docs.gitlab.com/ee/gitlab-basics/add-file.html#add-a-file-using-the-command-line) or push an existing Git repository with the following command:

```
cd existing_repo
git remote add origin https://gitlab.cs.mcgill.ca/jvybihal/prometheus.git
git branch -M main
git push -uf origin main
```

## Integrate with your tools

- [ ] [Set up project integrations](https://gitlab.cs.mcgill.ca/jvybihal/prometheus/-/settings/integrations)

## Collaborate with your team

- [ ] [Invite team members and collaborators](https://docs.gitlab.com/ee/user/project/members/)
- [ ] [Create a new merge request](https://docs.gitlab.com/ee/user/project/merge_requests/creating_merge_requests.html)
- [ ] [Automatically close issues from merge requests](https://docs.gitlab.com/ee/user/project/issues/managing_issues.html#closing-issues-automatically)
- [ ] [Enable merge request approvals](https://docs.gitlab.com/ee/user/project/merge_requests/approvals/)
- [ ] [Set auto-merge](https://docs.gitlab.com/ee/user/project/merge_requests/merge_when_pipeline_succeeds.html)

## Test and Deploy

Use the built-in continuous integration in GitLab.

- [ ] [Get started with GitLab CI/CD](https://docs.gitlab.com/ee/ci/quick_start/index.html)
- [ ] [Analyze your code for known vulnerabilities with Static Application Security Testing (SAST)](https://docs.gitlab.com/ee/user/application_security/sast/)
- [ ] [Deploy to Kubernetes, Amazon EC2, or Amazon ECS using Auto Deploy](https://docs.gitlab.com/ee/topics/autodevops/requirements.html)
- [ ] [Use pull-based deployments for improved Kubernetes management](https://docs.gitlab.com/ee/user/clusters/agent/)
- [ ] [Set up protected environments](https://docs.gitlab.com/ee/ci/environments/protected_environments.html)

***

# Editing this README

When you're ready to make this README your own, just edit this file and use the handy template below (or feel free to structure it however you want - this is just a starting point!). Thanks to [makeareadme.com](https://www.makeareadme.com/) for this template.

## Suggestions for a good README

Every project is different, so consider which of these sections apply to yours. The sections used in the template are suggestions for most open source projects. Also keep in mind that while a README can be too long and detailed, too long is better than too short. If you think your README is too long, consider utilizing another form of documentation rather than cutting out information.

## Name
Choose a self-explaining name for your project.

## Description
Let people know what your project can do specifically. Provide context and add a link to any reference visitors might be unfamiliar with. A list of Features or a Background subsection can also be added here. If there are alternatives to your project, this is a good place to list differentiating factors.

## Badges
On some READMEs, you may see small images that convey metadata, such as whether or not all the tests are passing for the project. You can use Shields to add some to your README. Many services also have instructions for adding a badge.

## Visuals
Depending on what you are making, it can be a good idea to include screenshots or even a video (you'll frequently see GIFs rather than actual videos). Tools like ttygif can help, but check out Asciinema for a more sophisticated method.

## Installation
Within a particular ecosystem, there may be a common way of installing things, such as using Yarn, NuGet, or Homebrew. However, consider the possibility that whoever is reading your README is a novice and would like more guidance. Listing specific steps helps remove ambiguity and gets people to using your project as quickly as possible. If it only runs in a specific context like a particular programming language version or operating system or has dependencies that have to be installed manually, also add a Requirements subsection.

## Usage
Use examples liberally, and show the expected output if you can. It's helpful to have inline the smallest example of usage that you can demonstrate, while providing links to more sophisticated examples if they are too long to reasonably include in the README.

## Support
Tell people where they can go to for help. It can be any combination of an issue tracker, a chat room, an email address, etc.

## Roadmap
If you have ideas for releases in the future, it is a good idea to list them in the README.

## Contributing
State if you are open to contributions and what your requirements are for accepting them.

For people who want to make changes to your project, it's helpful to have some documentation on how to get started. Perhaps there is a script that they should run or some environment variables that they need to set. Make these steps explicit. These instructions could also be useful to your future self.

You can also document commands to lint the code or run tests. These steps help to ensure high code quality and reduce the likelihood that the changes inadvertently break something. Having instructions for running tests is especially helpful if it requires external setup, such as starting a Selenium server for testing in a browser.

## Authors and acknowledgment
Show your appreciation to those who have contributed to the project.

## License
For open source projects, say how it is licensed.

## Project status
If you have run out of energy or time for your project, put a note at the top of the README saying that development has slowed down or stopped completely. Someone may choose to fork your project or volunteer to step in as a maintainer or owner, allowing your project to keep going. You can also make an explicit request for maintainers.
