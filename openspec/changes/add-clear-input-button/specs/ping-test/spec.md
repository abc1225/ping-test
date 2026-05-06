## MODIFIED Requirements

### Requirement: Target input has clear button
The target address TextInputLayout in PingTestFragment SHALL display a clear button (X icon) when there is text in the input field.

#### Scenario: Clear button shows when text is present
- **WHEN** the user types text into the target address input field
- **THEN** a clear button (X icon) is displayed at the end of the TextInputLayout

#### Scenario: Clear button hides when text is empty
- **WHEN** the target address input field is empty
- **THEN** the clear button is hidden

#### Scenario: Clicking clear button clears input
- **WHEN** the user clicks the clear button
- **THEN** the target address input field is cleared immediately

#### Scenario: Clear button works during test
- **WHEN** a ping test is running (test state is Running)
- **THEN** the clear button is not displayed (input is disabled during test)
