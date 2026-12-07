package com.infotel.seleniumrobot.grid.servlets.server;

import com.google.common.net.MediaType;
import com.infotel.seleniumrobot.grid.utils.Utils;
import org.apache.commons.io.IOUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.eclipse.jetty.http.HttpHeader;
import org.eclipse.jetty.http.HttpStatus;
import org.eclipse.jetty.io.Content;
import org.eclipse.jetty.server.Request;
import org.eclipse.jetty.server.Response;
import org.eclipse.jetty.util.Callback;
import org.zeroturnaround.zip.commons.FileUtils;

import java.io.*;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.UUID;

/**
 * Code imported from sterodium: selenium-grid-extensions
 *
 * @author Alexey Nikolaenko alexey@tcherezov.com
 * Date: 22/09/2015
 * <p>
 * Allows to upload zip archive with resources.
 * Zip contents will be stored in temporary folder,
 * absolute path will be returned in response body.
 */

public class FileServlet extends GridServlet {


    private static final String SERVLET_NAME = "FileServlet";
    public static final String UPLOAD_DIR = "upload";
    private static final Integer KEEP_DURATION = 24;
    public static final String FILE_PREFIX = "file:";
    private static final Logger logger = LogManager.getLogger(FileServlet.class.getName());

    /**
     * receive file uploaded from client and copy it to upload or upgrade directory according to the usage of this servlet
     * <p>
     * POST a zip file content to `/grid/admin/FileServlet` with `output` parameter will unzip the file to the hub.
     * `output` values can be 'upgrade' to place file to `<grid_root>/upgrade` folder,
     * or any path value which will unzip file under `<grid_root>/upload/<your_path>/<some_random_id>`.
     * This returns the path where files where unzipped
     */
    @Override
    protected void doPost(Request req, Response resp, Callback callback) {

        // removed files older than 24 hours
        removeOldFiles();

        String contentType = getContentType(req);
        if (!MediaType.OCTET_STREAM.toString().equals(contentType)) {
            Response.writeError(req, resp, callback, HttpStatus.BAD_REQUEST_400, "Content type " + contentType + " is not supported");
            return;
        }

        try {
            File tempFile = File.createTempFile("selenium_node", ".zip");
            try (InputStream inputStream = Content.Source.asInputStream(req);
                 OutputStream outputStream = new FileOutputStream(tempFile)) {
                IOUtils.copy(inputStream, outputStream);
            }

            File imagesBaseDir = Utils.unZip(tempFile);
            if (!tempFile.delete()) {
                throw new IOException("Unable to delete file: " + tempFile);
            }

            String subDir;
            if (getParameter(req, "output") != null) {
                subDir = UPLOAD_DIR + "/" + getParameter(req, "output") + "/" + UUID.randomUUID();

            } else {
                subDir = UPLOAD_DIR + "/temp";
            }
            File copyTo = Paths.get(Utils.getRootdir(), subDir).toFile();
            FileUtils.copyDirectory(imagesBaseDir, copyTo);
            logger.info("file uploaded to " + copyTo.getAbsolutePath());

            String reply;
            if ("true".equalsIgnoreCase(getParameter(req, "localPath"))) {
                reply = new File(subDir).getAbsolutePath().replace("\\", "/");
            } else {
                reply = FILE_PREFIX + subDir.replace("\\", "/");
            }
            new ServletResponse(HttpStatus.OK_200, reply).send(resp, callback);
        } catch (IOException e) {
            Response.writeError(req, resp, callback, HttpStatus.BAD_REQUEST_400, "Error while handling request: " + e.getMessage());
        }
    }

    /**
     * Allow downloading of files in upload folder
     * GET `/grid/admin/FileServlet?file=file:<filePath>` will download file present in the `upload` directory only. The path is relative to this folder
     * GET `/grid/admin/FileServlet/<filePath>` will download file present in the `upload` directory only. The path is relative to this folder. This is used by mobile tests to make application file available to appium.
     */
    @Override
    protected void doGet(Request req, Response resp, Callback callback) {
        try {
            String fileLocation = getParameter(req, "file");
            if (fileLocation != null) {
                if (!fileLocation.startsWith(FILE_PREFIX)) {
                    Response.writeError(req, resp, callback, HttpStatus.BAD_REQUEST_400, "file parameter must begin with 'file:'");
                    return;
                }
            } else {
                String path = req.getHttpURI().getDecodedPath();
                int index = path.indexOf(SERVLET_NAME + "/");
                String relativePath = index < 0 ? path : path.substring(index + SERVLET_NAME.length() + 1);
                fileLocation = FILE_PREFIX + (relativePath.startsWith("/") ? relativePath.substring(1) : relativePath);
            }

            // only files in upload folder will be allowed
            if (!fileLocation.startsWith(FILE_PREFIX + UPLOAD_DIR + "/")) {
                Response.writeError(req, resp, callback, HttpStatus.NOT_ACCEPTABLE_406, "file not found: " + fileLocation);
                return;
            }

            File toDownload = Paths.get(Utils.getRootdir(), fileLocation.replace(FILE_PREFIX, "")).toFile();
            if (!toDownload.isFile() || !toDownload.toPath().normalize().startsWith(Paths.get(Utils.getRootdir()))) {
                Response.writeError(req, resp, callback, HttpStatus.NOT_FOUND_404, fileLocation + " not found");
                return;
            }

            resp.getHeaders().put("content-disposition", String.format("attachment; filename=\"%s\"", toDownload.getName()));
            resp.getHeaders().put(HttpHeader.CONTENT_LENGTH, toDownload.length());
            Content.copy(Content.Source.from(toDownload.toPath()), resp, callback);

        } catch (Exception e) {
            Response.writeError(req, resp, callback, HttpStatus.BAD_REQUEST_400, "Error while handling request: " + e.getMessage());
        }
    }
    /**
     * Remove files / folders older than 1 day
     */
    private void removeOldFiles() {

        if (!Paths.get(Utils.getRootdir(), UPLOAD_DIR).toFile().isDirectory()) {
            return;
        }

        try {
            Instant deleteDate = Instant.now().minus(Duration.ofHours(KEEP_DURATION));

            Files.walk(Paths.get(Utils.getRootdir(), UPLOAD_DIR), FileVisitOption.FOLLOW_LINKS)
                    .filter(path -> path.toFile().lastModified() < deleteDate.toEpochMilli())
                    .sorted(Comparator.reverseOrder())
                    .map(Path::toFile)
                    .forEach(File::delete);
        } catch (IOException e) {
            //
        }

    }
}
