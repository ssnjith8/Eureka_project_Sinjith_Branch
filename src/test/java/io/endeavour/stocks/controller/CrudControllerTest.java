package io.endeavour.stocks.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.endeavour.stocks.entity.crud.Person;
import io.endeavour.stocks.request.SpecificPriceHistoryRequestVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc //Signal to Spring Junit test framework that we are going to use MockMVC to generate requests and process responses
class CrudControllerTest {

    private static final Logger LOGGER = LoggerFactory.getLogger(CrudControllerTest.class);

    @Autowired
    MockMvc mockMvc;

    //objectMapper is used to convert a JSON String to object and vice versa
    ObjectMapper objectMapper = JsonMapper.builder().addModule(new JavaTimeModule()).build();

    //This threadLocal object is shared between the methods that are executed by the same Thread
    ThreadLocal<Person> personThreadLocal = new ThreadLocal<>();

    @Test
    public void getPerson_NotFound() throws Exception {

        //Request Builder is building a request with the URL and the http verb to used in the request
        MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.get("/crud/getPerson?personID=762");

        //Assert statement is built into andExpect call
        mockMvc.perform(requestBuilder)
                .andExpect(MockMvcResultMatchers.status().isNotFound()); //Checking the Http status from the response is 404 or not using ResultMatcher
    }

    @Test
    public void getPerson_Exists() throws Exception{
        MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.get("/crud/getPerson?personID=2018");

        MvcResult mvcResult = mockMvc.perform(requestBuilder)
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andReturn();

        String contentAsString = mvcResult.getResponse().getContentAsString(); //Extract contents of ResponseBody to String
        LOGGER.info("Http Response extracted as a String is {} ", contentAsString);

        Person returnedPerson = objectMapper.readValue(contentAsString, Person.class); //Object Mapper readValue call converts a JSON String to an object
        LOGGER.info("Person object returned is {} ", returnedPerson);

        assertEquals("Godzilla", returnedPerson.getFirstName());

        assertEquals(1980, returnedPerson.getDob().getYear());
    }


    @Nested
    class UpdateDeletePerson{

        @BeforeEach //Signifies that this code needs to run before each and every Test case runs
        public void insertPerson() throws Exception {

            String inputJSON = readJsonfromFile("data/create-person.json");
            LOGGER.info("JSON to be inserted into the Person table is {}",inputJSON);

            Person personBeforeInsertion = objectMapper.readValue(inputJSON, Person.class);

            //This requestBuilder will be able to construct a Http Request with verb POST, content type being json and
            //adding inputJSON to Http Request Body
            MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.post("/crud/insertPerson")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(inputJSON);

            MvcResult mvcResult = mockMvc.perform(requestBuilder)
                    .andExpect(MockMvcResultMatchers.status().isOk())
                    .andReturn();

            String contentAsString = mvcResult.getResponse().getContentAsString();

            Person personAfterInsertion = objectMapper.readValue(contentAsString, Person.class);
            LOGGER.info("Person object after insertion is {}", personAfterInsertion);

//            assertTrue(personAfterInsertion.getPersonID()!=0);
//
//            assertEquals(personBeforeInsertion.getAddressList().size(), personAfterInsertion.getAddressList().size());
//
//            assertEquals(personBeforeInsertion, personAfterInsertion);

            //@BeforeEach and its @Test will be run in the same thread, therefore sharing the insertedPerson to the @Test method through a ThreadLocal
            personThreadLocal.set(personAfterInsertion);
        }


        @Test
        public void updatePerson_HappyPath() throws Exception {
            Person originalInsertedPerson = personThreadLocal.get();

            Person person = originalInsertedPerson.clone();

            LOGGER.info("Person before update is {}", person);

            person.setFirstName("Kong");
            person.setLastName("Gigantus");
            person.setDob(LocalDate.parse("1933-01-01", DateTimeFormatter.ofPattern("yyyy-MM-dd")));

            MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.put("/crud/updatePerson?personID=" + person.getPersonID())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsBytes(person));//Convert person object from above to a Json String using objectMapper.writeValueAsBytes call

            MvcResult mvcResult = mockMvc.perform(requestBuilder)
                    .andExpect(MockMvcResultMatchers.status().isOk())
                    .andReturn();

            String contentAsString = mvcResult.getResponse().getContentAsString();
            Person updatedPerson = objectMapper.readValue(contentAsString, Person.class);
            LOGGER.info("Person after update is {}", updatedPerson);

            assertTrue(person.equals(updatedPerson));
            assertFalse(originalInsertedPerson.equals(updatedPerson));
            personThreadLocal.remove(); //After your thread execution is done, good practise to wipe your ThreadLocal blank
        }

        @Test
        public void updatePerson_PersonIDMismatch() throws Exception{
            Person originalInsertedPerson = personThreadLocal.get();

            Person person = originalInsertedPerson.clone();

            LOGGER.info("Person before update is {}", person);

            person.setFirstName("Kong");
            person.setLastName("Gigantus");
            person.setDob(LocalDate.parse("1933-01-01", DateTimeFormatter.ofPattern("yyyy-MM-dd")));

            MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.put("/crud/updatePerson?personID=100")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsBytes(person));//Convert person object from above to a Json String using objectMapper.writeValueAsBytes call

            mockMvc.perform(requestBuilder)
                    .andExpect(MockMvcResultMatchers.status().isBadRequest());
            personThreadLocal.remove();
        }

        @Test
        public void deletePerson_HappyPath() throws Exception{
            Person personToBeDeleted = personThreadLocal.get();

            MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.delete("/crud/deletePerson?personID=" + personToBeDeleted.getPersonID());
            mockMvc.perform(requestBuilder)
                    .andExpect(MockMvcResultMatchers.status().isOk());

            personThreadLocal.remove();
        }

        @Test
        public void deletePerson_DoesNotExist() throws Exception{
            Person personToBeDeleted = personThreadLocal.get();

            MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.delete("/crud/deletePerson?personID=100");
            mockMvc.perform(requestBuilder)
                    .andExpect(MockMvcResultMatchers.status().isBadRequest());

            personThreadLocal.remove();
        }
    }

    /**
     * Method to read a file as a String from the given input File Path
     * @param filePath
     * @return
     * @throws IOException
     */
    public String readJsonfromFile(String filePath) throws IOException {
        Resource resource = new ClassPathResource(filePath);
        return Files.readString(resource.getFile().toPath());
    }


}